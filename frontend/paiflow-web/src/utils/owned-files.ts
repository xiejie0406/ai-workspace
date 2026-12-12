type FileScope = {
  key: string;
  authorization: string;
  spaceId: string;
  center: string;
};
const FILE =
  /^paiflow-file:([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})$/;
const IMAGE_FIELDS = new Set([
  'downloadLink',
  'avatar',
  'avatarIcon',
  'avatarUrl',
  'botAvatar',
  'icon',
  'iconUrl',
  'fileUrl',
  'imageUrl',
  'backgroundImage',
  'appBackground',
  'pcBackground',
  'url',
]);
const SERIALIZED_FIELDS = new Set([
  'advancedConfig',
  'flowConfig',
  'data',
  'canvasJson',
  'modelConfig',
  'chatBackground',
  'chatBackgroundInfo',
]);
function plain(value: unknown): value is Record<string, unknown> {
  if (!value || typeof value !== 'object') return false;
  const prototype = Object.getPrototypeOf(value);
  return prototype === null || Object.getPrototypeOf(prototype) === null;
}
/** 临时浏览器展示映射；正式保存仍是中心opaque引用，不保存objectURL或另一套文件归属。 */
export class OwnedFileTransport {
  private scope: string | null = null;
  private generation = 0;
  private bytes = 0;
  private display = new Map<string, Promise<string>>();
  private source = new Map<string, string>();
  constructor(
    private current: () => FileScope,
    private load: (id: string, scope: FileScope) => Promise<Blob>,
    private create: (blob: Blob) => string,
    private revoke: (url: string) => void
  ) {}
  invalidate(): void {
    for (const url of this.source.keys()) this.revoke(url);
    this.source.clear();
    this.display.clear();
    this.scope = null;
    this.generation++;
    this.bytes = 0;
  }
  ticket(): { key: string; generation: number } {
    const scope = this.synchronize();
    return { key: scope.key, generation: this.generation };
  }
  accepts(ticket: { key: string; generation: number }): boolean {
    const scope = this.synchronize();
    return ticket.key === scope.key && ticket.generation === this.generation;
  }
  private synchronize(): FileScope {
    const current = this.current();
    if (current.key !== this.scope) {
      for (const url of this.source.keys()) this.revoke(url);
      this.source.clear();
      this.display.clear();
      this.scope = current.key;
      this.generation++;
      this.bytes = 0;
    }
    return current;
  }
  normalize(value: unknown, key = ''): unknown {
    this.synchronize();
    if (typeof value === 'string') {
      if (this.source.has(value)) return this.source.get(value)!;
      if (value.startsWith('blob:') && IMAGE_FIELDS.has(key))
        throw new Error('文件显示作用域已变化，请重新打开资源');
      if (
        SERIALIZED_FIELDS.has(key) &&
        /^[{[]/.test(value.trim()) &&
        value.includes('blob:')
      ) {
        try {
          const parsed = JSON.parse(value);
          const normalized = this.normalize(parsed, key);
          return normalized === parsed ? value : JSON.stringify(normalized);
        } catch (error) {
          if (
            error instanceof Error &&
            error.message.includes('文件显示作用域')
          )
            throw error;
        }
      }
      return value;
    }
    if (Array.isArray(value)) {
      const output = value.map(item => this.normalize(item, key));
      return output.some((item, index) => item !== value[index])
        ? output
        : value;
    }
    if (plain(value)) {
      let changed = false;
      const output = Object.fromEntries(
        Object.entries(value).map(([name, item]) => {
          const normalized = this.normalize(item, name);
          if (normalized !== item) changed = true;
          return [name, normalized];
        })
      );
      return changed ? output : value;
    }
    return value;
  }
  needsHydration(value: unknown, key = '', depth = 0): boolean {
    if (depth > 64) return false;
    if (typeof value === 'string') {
      if (IMAGE_FIELDS.has(key) && FILE.test(value)) return true;
      if (
        SERIALIZED_FIELDS.has(key) &&
        /^[{[]/.test(value.trim()) &&
        value.includes('paiflow-file:')
      ) {
        try {
          return this.needsHydration(JSON.parse(value), key, depth + 1);
        } catch {
          return false;
        }
      }
      return false;
    }
    if (Array.isArray(value))
      return value.some(item => this.needsHydration(item, key, depth + 1));
    if (plain(value))
      return Object.entries(value).some(([key, item]) =>
        this.needsHydration(item, key, depth + 1)
      );
    return false;
  }
  async hydrate(value: unknown): Promise<unknown> {
    const captured = this.synchronize();
    const generation = this.generation;
    let references = 0;
    const walk = async (
      value: unknown,
      key: string,
      depth: number
    ): Promise<unknown> => {
      if (depth > 64) throw new Error('文件显示数据嵌套超限');
      if (
        typeof value === 'string' &&
        SERIALIZED_FIELDS.has(key) &&
        /^[{[]/.test(value.trim()) &&
        value.includes('paiflow-file:')
      ) {
        try {
          const parsed = JSON.parse(value);
          return JSON.stringify(await walk(parsed, key, depth + 1));
        } catch (error) {
          if (!(error instanceof SyntaxError)) throw error;
        }
      }
      if (typeof value === 'string' && IMAGE_FIELDS.has(key)) {
        const match = FILE.exec(value);
        if (!match) return value;
        if (++references > 64) throw new Error('单次文件显示请求超过64项');
        let pending = this.display.get(value);
        if (!pending) {
          if (this.display.size >= 128)
            throw new Error('当前文件预览已达128项，请关闭后重新打开资源');
          pending = this.load(match[1]!, captured)
            .then(blob => {
              if (
                this.current().key !== captured.key ||
                this.generation !== generation
              )
                throw new Error('文件读取期间登录或空间已变化');
              if (
                blob.size > 20 * 1024 * 1024 ||
                this.bytes + blob.size > 64 * 1024 * 1024
              )
                throw new Error('私有文件预览超过单项20MiB或总量64MiB');
              const url = this.create(blob);
              this.bytes += blob.size;
              this.source.set(url, value);
              return url;
            })
            .catch(error => {
              if (this.display.get(value) === pending)
                this.display.delete(value);
              throw error;
            });
          this.display.set(value, pending);
        }
        return pending;
      }
      if (Array.isArray(value))
        return Promise.all(value.map(item => walk(item, key, depth + 1)));
      if (plain(value))
        return Object.fromEntries(
          await Promise.all(
            Object.entries(value).map(async ([name, item]) => [
              name,
              await walk(item, name, depth + 1),
            ])
          )
        );
      return value;
    };
    const output = await walk(value, '', 0);
    if (this.current().key !== captured.key || this.generation !== generation)
      throw new Error('文件显示结果已过期');
    return output;
  }
}
