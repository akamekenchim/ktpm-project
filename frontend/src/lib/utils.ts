export { cn } from "cn"

export function getErrorMessage(err: unknown, fallback = "Đã có lỗi xảy ra"): string {
  return err instanceof Error ? err.message : fallback;
}
