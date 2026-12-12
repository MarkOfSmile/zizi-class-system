/**
 * 仅用于 Jest 的内存文件系统替身，模拟 expo-file-system 的 File / Directory / Paths。
 */

export interface MemoryFileRecord {
  content: string;
  size: number;
}

interface UriCarrier {
  uri: string;
}

function partUri(part: string | UriCarrier): string {
  return typeof part === 'string' ? part : part.uri;
}

function joinUri(...parts: (string | UriCarrier)[]): string {
  const [first, ...rest] = parts.map(partUri);
  let uri = first.replace(/\/+$/, '');
  rest.forEach((part) => {
    uri = `${uri}/${part.replace(/^\/+/, '')}`;
  });
  return uri;
}

class MemoryFileSystem {
  readonly files = new Map<string, MemoryFileRecord>();
  readonly directories = new Set<string>();

  reset(): void {
    this.files.clear();
    this.directories.clear();
  }

  setFile(uri: string, size: number, content = ''): void {
    this.files.set(uri, { content, size });
  }

  hasFile(uri: string): boolean {
    return this.files.has(uri);
  }

  readFile(uri: string): string | null {
    return this.files.get(uri)?.content ?? null;
  }
}

export const memoryFileSystem = new MemoryFileSystem();

class MemoryFile {
  readonly uri: string;

  constructor(...parts: (string | MemoryFile | MemoryDirectory)[]) {
    this.uri = joinUri(...parts);
  }

  get exists(): boolean {
    return memoryFileSystem.files.has(this.uri);
  }

  get size(): number {
    return memoryFileSystem.files.get(this.uri)?.size ?? 0;
  }

  async text(): Promise<string> {
    const record = memoryFileSystem.files.get(this.uri);
    if (!record) {
      throw new Error(`File not found: ${this.uri}`);
    }
    return record.content;
  }

  async write(content: string): Promise<void> {
    memoryFileSystem.files.set(this.uri, { content, size: content.length });
  }

  delete(): void {
    memoryFileSystem.files.delete(this.uri);
  }
}

class MemoryDirectory {
  readonly uri: string;

  constructor(...parts: (string | MemoryFile | MemoryDirectory)[]) {
    this.uri = joinUri(...parts);
  }

  get exists(): boolean {
    return memoryFileSystem.directories.has(this.uri);
  }

  create(): void {
    let current = this.uri;
    while (current.length > 0 && !memoryFileSystem.directories.has(current)) {
      memoryFileSystem.directories.add(current);
      const slash = current.lastIndexOf('/');
      if (slash <= 'file://'.length) {
        break;
      }
      current = current.slice(0, slash);
    }
  }
}

export function createMemoryFileSystemMock(): {
  File: typeof MemoryFile;
  Directory: typeof MemoryDirectory;
  Paths: { cache: MemoryDirectory; document: MemoryDirectory };
} {
  const cache = new MemoryDirectory('file:///cache');
  cache.create();
  return {
    File: MemoryFile,
    Directory: MemoryDirectory,
    Paths: { cache, document: new MemoryDirectory('file:///document') },
  };
}
