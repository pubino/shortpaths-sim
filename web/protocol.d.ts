export type Point = [x: number, y: number];
export type Arc = [tail: number, head: number, time: number];
export interface Search {
  limit: number;
  distances: number[];
  parents: (number | null | undefined)[];
  finished: number[];
  tree: number[];
  done: boolean;
}
export interface Result {
  nodes: Point[];
  arcs: Arc[];
  search: Search | null | undefined;
  undo: boolean;
}
export type Operation =
  | { action: "status" | "setup" | "step" | "undo" | "reset" | "zero" }
  | { action: "generate"; size: number; seed: number }
  | { action: "weights"; seed: number }
  | { action: "node"; x: number; y: number; connect?: number; both?: boolean }
  | { action: "move"; node: number; x: number; y: number }
  | { action: "link"; tail: number; head: number; both: boolean }
  | { action: "time"; arc: number; time: number };
export type Request = { id: number; parameters: Operation };
export type Reply =
  | { type: "ready" | "fatal" }
  | { type: "result"; id: number; result: Result }
  | { type: "error"; id: number; message: string };
export interface WorkerScope {
  importScripts(url: string): void;
  location: Location;
  loadPyodide(options: { indexURL: string }): Promise<{
    FS: { writeFile(path: string, contents: string): void };
    runPython(code: string): (parameters: string) => {
      toJs(options: { create_pyproxies: false; dict_converter: typeof Object.fromEntries }): Result;
      destroy(): void;
    };
  }>;
  onmessage: (event: MessageEvent<Request>) => void;
  postMessage(message: Reply): void;
}
