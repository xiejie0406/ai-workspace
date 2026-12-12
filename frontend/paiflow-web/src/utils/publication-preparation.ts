export interface PreparationTicket {
  scope: string;
  key: string;
  generation: number;
}

interface Candidate {
  id: string;
  workflowVersionId: number;
  applicationId: string;
  applicationRevision: number;
}

/** 只保留本次页面读过的唯一准备；不替后台选择版本或生成发布许可。 */
export class PublicationPreparationTransport {
  private scope: string | null = null;
  private sequence = 0;
  private reads = new Map<string, number>();
  private candidates = new Map<string, Candidate>();

  setScope(scope: string | null): void {
    if (scope !== this.scope) {
      this.reads.clear();
      this.candidates.clear();
      this.scope = scope;
    }
  }

  begin(botId: number, type: string): PreparationTicket {
    if (!this.scope || !Number.isSafeInteger(botId) || botId < 1 || !['API', 'MARKET'].includes(type)) {
      throw new Error('请先登录并选择有效的智能体发布渠道');
    }
    const key = `${botId}:${type}`;
    this.candidates.delete(key);
    this.reads.delete(key);
    this.reads.set(key, ++this.sequence);
    while (this.reads.size > 128) {
      const oldest = this.reads.keys().next().value;
      if (oldest === undefined) break;
      this.reads.delete(oldest);
      this.candidates.delete(oldest);
    }
    return { scope: this.scope, key, generation: this.sequence };
  }

  commit(ticket: PreparationTicket, response: unknown): void {
    this.current(ticket);
    if (!response || typeof response !== 'object') throw new Error('发布准备响应不完整');
    const packet = response as { success?: unknown; data?: unknown };
    if (!packet.data || typeof packet.data !== 'object') throw new Error('发布准备缺少候选版本');
    const data = packet.data as { publishType?: unknown; success?: unknown; preparationId?: unknown; preparations?: unknown };
    if (data.publishType !== ticket.key.split(':')[1] || typeof packet.success !== 'boolean' || typeof data.success !== 'boolean' || !Array.isArray(data.preparations)) {
      throw new Error('发布准备渠道或候选版本不完整');
    }
    // 没有或有多个有效准备时，只保留后台原回执供页面呈现，不擅自挑最新。
    if (!packet.success || !data.success || data.preparationId === null) return;
    if (data.preparations.length !== 1) throw new Error('存在多个发布准备，请先明确选择固定版本');
    const item = data.preparations[0] as Partial<Candidate> | null;
    if (!item || typeof item.id !== 'string' || !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(item.id) || item.id !== data.preparationId ||
      typeof item.applicationId !== 'string' || !item.applicationId || !Number.isSafeInteger(item.workflowVersionId) || (item.workflowVersionId ?? 0) < 1 ||
      !Number.isSafeInteger(item.applicationRevision) || (item.applicationRevision ?? -1) < 0) {
      throw new Error('发布准备的固定应用或版本回执无效');
    }
    this.candidates.set(ticket.key, item as Candidate);
  }

  preparePublish(botId: number, type: string, supplied?: unknown): string {
    const candidate = this.candidates.get(`${botId}:${type}`);
    if (!this.scope || !candidate || (supplied !== undefined && supplied !== candidate.id)) {
      throw new Error('请先读取并确认此渠道唯一有效的固定版本发布准备');
    }
    return candidate.id;
  }

  completed(botId: number, type: string): void {
    this.candidates.delete(`${botId}:${type}`);
  }

  private current(ticket: PreparationTicket): void {
    if (!this.scope || ticket.scope !== this.scope || this.reads.get(ticket.key) !== ticket.generation) {
      throw new Error('登录、空间或发布准备已变化，请重新读取');
    }
  }
}
