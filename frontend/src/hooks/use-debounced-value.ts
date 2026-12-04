import { useEffect, useState } from "react";

/** Trả về giá trị sau khi người dùng ngừng thay đổi trong `delay` ms (dùng cho ô tìm kiếm). */
export function useDebouncedValue<T>(value: T, delay = 300): T {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const id = window.setTimeout(() => setDebounced(value), delay);
    return () => window.clearTimeout(id);
  }, [value, delay]);
  return debounced;
}
