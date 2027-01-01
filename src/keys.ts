// Split comma/newline-separated secret strings, trimming whitespace and dropping duplicates.
export function parseKeyList(...sources: Array<string | undefined>): string[] {
  const seen = new Set<string>();
  for (const source of sources) {
    if (!source) {
      continue;
    }
    for (const part of source.split(/[\s,]+/)) {
      const trimmed = part.trim();
      if (trimmed.length > 0) {
        seen.add(trimmed);
      }
    }
  }
  return Array.from(seen);
}

function randomIndex(length: number): number {
  const buf = new Uint32Array(1);
  crypto.getRandomValues(buf);
  const value = buf[0] ?? 0;
  return value % length;
}

export interface KeyRotator {
  next: (pool: string, keys: readonly string[]) => string | null;
  reset: () => void;
}

// Random initial offset per Worker isolate, then strict round-robin so consecutive
// requests never hit the same key when more than one key is configured.
export function createKeyRotator(): KeyRotator {
  const cursors = new Map<string, number>();

  const next = (pool: string, keys: readonly string[]): string | null => {
    if (keys.length === 0) {
      return null;
    }
    if (keys.length === 1) {
      return keys[0] ?? null;
    }

    const current = cursors.get(pool);
    const index = current === undefined ? randomIndex(keys.length) : current % keys.length;
    cursors.set(pool, (index + 1) % keys.length);
    return keys[index] ?? null;
  };

  return {
    next,
    reset: () => {
      cursors.clear();
    },
  };
}
