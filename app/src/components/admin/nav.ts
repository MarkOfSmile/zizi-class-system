/**
 * 管理侧路由参数工具：动态路由参数可能是 string 或 string[]。
 */
export function firstParam(value: string | string[] | undefined): string {
  if (Array.isArray(value)) {
    return value[0] ?? '';
  }
  return value ?? '';
}
