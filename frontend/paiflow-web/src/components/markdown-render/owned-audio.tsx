import React, { useEffect, useRef, useState } from 'react';
import { defaultUrlTransform, type ExtraProps } from 'react-markdown';
import useSpaceStore from '@/store/space-store';
import { hydrateOwnedFiles, normalizeOwnedFileRequest } from '@/utils/http';

const OWNED =
  /^paiflow-file:[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;

/** 只保留原audio/source的中心引用；其余URL继续原Markdown默认过滤。 */
export function ownedAudioUrl(
  url: string,
  key: string,
  node: { tagName: string }
): string {
  return key === 'src' &&
    ['audio', 'source'].includes(node.tagName) &&
    OWNED.test(url)
    ? url
    : defaultUrlTransform(url);
}

function useOwnedAudioSource(source: string | undefined): string | undefined {
  const [display, setDisplay] = useState<{ source: string; url: string }>();
  useEffect(() => {
    if (!source || !OWNED.test(source)) return;
    let active = true;
    const scope = (): string => {
      const s = useSpaceStore.getState();
      return `${localStorage.getItem('accessToken') || ''}\u0000${s.spaceType}\u0000${s.enterpriseId}\u0000${s.spaceId}`;
    };
    const captured = scope();
    const invalidate = (): void => {
      if (scope() !== captured) {
        active = false;
        setDisplay(undefined);
      }
    };
    const unsubscribe = useSpaceStore.subscribe(invalidate);
    window.addEventListener('storage', invalidate);
    setDisplay(undefined);
    void hydrateOwnedFiles({ fileUrl: source })
      .then(value => {
        if (!active || scope() !== captured) return;
        if (
          normalizeOwnedFileRequest(value).fileUrl !== source ||
          !value.fileUrl.startsWith('blob:')
        )
          return;
        setDisplay({ source, url: value.fileUrl });
      })
      .catch(() => {
        if (active) setDisplay(undefined);
      });
    return () => {
      active = false;
      unsubscribe();
      window.removeEventListener('storage', invalidate);
    };
  }, [source]);
  if (!source || !OWNED.test(source)) return source;
  if (display?.source !== source) return undefined;
  try {
    return normalizeOwnedFileRequest({ fileUrl: display.url }).fileUrl ===
      source
      ? display.url
      : undefined;
  } catch {
    return undefined;
  }
}

export function OwnedAudio({
  node: _node,
  src,
  ...props
}: React.ComponentProps<'audio'> & ExtraProps): React.ReactElement {
  return <audio {...props} src={useOwnedAudioSource(src)} />;
}

export function OwnedAudioSource({
  node: _node,
  src,
  ...props
}: React.ComponentProps<'source'> & ExtraProps): React.ReactElement {
  const resolved = useOwnedAudioSource(src);
  const element = useRef<HTMLSourceElement>(null);
  useEffect(() => {
    const parent = element.current?.parentElement;
    if (src && OWNED.test(src) && parent instanceof HTMLAudioElement)
      parent.load();
  }, [resolved, src]);
  return <source {...props} ref={element} src={resolved} />;
}
