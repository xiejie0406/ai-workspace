import { message } from 'antd';
import { v4 as uuid } from 'uuid';
import useSpaceStore from '@/store/space-store';
import { getFixedUrl, getAuthorization } from '@/components/workflow/utils';
import { hydrateOwnedFiles } from '@/utils/http';
const requests = new WeakMap<Blob, { scope: string; key: string }>();
export function ownedImageRequestKey(file: Blob): string {
  const state = useSpaceStore.getState();
  const scope = JSON.stringify([
    getAuthorization(),
    state.spaceType,
    state.enterpriseId,
    state.spaceId,
  ]);
  let receipt = requests.get(file);
  if (!receipt || receipt.scope !== scope) {
    receipt = { scope, key: uuid() };
    requests.set(file, receipt);
  }
  return receipt.key;
}
interface UploadOptions {
  file: string | Blob;
  onSuccess?: (body: unknown) => void;
  onError?: (error: Error) => void;
  onProgress?: (event: { percent: number }) => void;
}
/** 原Upload组件仍消费同一LegacyResult；实际上传、读图与持久引用由中心唯一归属。 */
export function uploadOwnedImage(options: UploadOptions): {
  abort: () => void;
} {
  const controller = new AbortController();
  const run = async (): Promise<void> => {
    if (!(options.file instanceof Blob)) throw new Error('图片文件无效');
    const state = useSpaceStore.getState();
    const authorization = getAuthorization();
    const scope = JSON.stringify([
      authorization,
      state.spaceType,
      state.enterpriseId,
      state.spaceId,
    ]);
    const current = (): string => {
      const selected = useSpaceStore.getState();
      return JSON.stringify([
        getAuthorization(),
        selected.spaceType,
        selected.enterpriseId,
        selected.spaceId,
      ]);
    };
    const key = ownedImageRequestKey(options.file);
    const form = new FormData();
    form.append('file', options.file);
    const response = await fetch(getFixedUrl('/image/upload'), {
      method: 'POST',
      headers: {
        Authorization: authorization,
        ...(state.spaceId ? { 'space-id': state.spaceId } : {}),
        'X-PaiFlow-Request-Key': key,
      },
      body: form,
      signal: controller.signal,
      redirect: 'error',
    });
    if (current() !== scope) throw new Error('图片上传期间登录或空间已变化');
    const packet = await response.json();
    if (!response.ok || packet?.code !== 0)
      throw new Error(
        packet?.message || packet?.desc || '图片上传未被中心确认'
      );
    const result = await hydrateOwnedFiles(packet);
    if (current() !== scope) throw new Error('图片显示作用域已变化');
    options.onProgress?.({ percent: 100 });
    options.onSuccess?.(result);
  };
  void run().catch(error => {
    if (!controller.signal.aborted) {
      message.error(error instanceof Error ? error.message : '图片上传失败');
      options.onError?.(
        error instanceof Error ? error : new Error('图片上传失败')
      );
    }
  });
  return { abort: () => controller.abort() };
}
