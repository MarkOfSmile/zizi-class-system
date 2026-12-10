/**
 * 登录态持久化类型出口。
 *
 * <p>运行时由 Metro 按平台选择 `sessionStorage.native.ts` 或 `sessionStorage.web.ts`；
 * 本文件仅供 TypeScript 解析统一签名，原生实现作为类型基准。</p>
 */
export type { StoredSessionCandidate } from './sessionStorage.native';
export {
  readStoredSessionCandidates,
  writeStoredSession,
  clearStoredSession,
} from './sessionStorage.native';
