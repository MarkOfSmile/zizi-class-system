/**
 * class-system 后端契约类型。
 *
 * <p>后端所有 Long 主键统一序列化为字符串，避免 JavaScript 精度丢失。</p>
 */

export interface User {
  id: string;
  phone: string;
  nickname?: string;
  createdAt?: string;
}

export interface LoginResult {
  token: string;
  expiresIn: number;
  user: User;
}

export interface Note {
  id: string;
  title: string;
  content: string;
  attachmentId?: string;
  createdAt: string;
  updatedAt: string;
}

export interface NoteInput {
  title: string;
  content: string;
  attachmentId?: string;
}

export interface PageParam {
  pageNumber: number;
  pageSize: number;
  total: number;
  totalPage: number;
}
