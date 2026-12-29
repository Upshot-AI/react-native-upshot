import { useSyncExternalStore } from 'react';

export type LogEntry = { id: number; ok: boolean; text: string };

let entries: LogEntry[] = [];
let nextId = 1;
const listeners = new Set<() => void>();

const publish = (next: LogEntry[]) => {
  entries = next;
  listeners.forEach((listener) => listener());
};

export const short = (value: unknown, max = 300) => {
  const text = String(typeof value === 'string' ? value : JSON.stringify(value));
  return text.length > max ? `${text.slice(0, max)}…` : text;
};

/** Newest first; also printed to the console as `[UPSHOT] OK|FAIL …`. */
export function addLog(ok: boolean, text: string) {
  console.log(`[UPSHOT] ${ok ? 'OK  ' : 'FAIL'} ${text}`);
  publish([{ id: nextId++, ok, text }, ...entries].slice(0, 300));
}

export const clearLog = () => publish([]);

export const useLog = () =>
  useSyncExternalStore(
    (listener) => {
      listeners.add(listener);
      return () => listeners.delete(listener);
    },
    () => entries
  );
