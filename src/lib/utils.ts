import { clsx, type ClassValue } from "clsx"
import { twMerge } from "tailwind-merge"

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs))
}

/** "City, State" — drops either half that's missing (no campus set yet) instead of a dangling comma. */
export function formatLocation(city: string, state: string) {
  return [city, state].filter(Boolean).join(", ")
}
