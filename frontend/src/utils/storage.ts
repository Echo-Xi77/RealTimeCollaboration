const POSITION_KEY = 'rtc.focusPosition'
const TOKEN_KEY = 'rtc.token'

export const tokenStorage = {
  get(): string | null {
    return localStorage.getItem(TOKEN_KEY)
  },
  set(token: string): void {
    sessionStorage.removeItem(POSITION_KEY)
    localStorage.setItem(TOKEN_KEY, token)
  },
  clear(): void {
    sessionStorage.removeItem(POSITION_KEY)
    localStorage.removeItem(TOKEN_KEY)
  },
}

export interface FocusPosition {
  x: number
  y: number
}

export const focusPositionStorage = {
  get(): FocusPosition | null {
    try {
      const point = JSON.parse(sessionStorage.getItem(POSITION_KEY) ?? 'null')
      return Number.isFinite(point?.x) && Number.isFinite(point?.y) ? point : null
    } catch {
      return null
    }
  },
  set(point: FocusPosition | null) {
    if (point) sessionStorage.setItem(POSITION_KEY, JSON.stringify(point))
    else sessionStorage.removeItem(POSITION_KEY)
  },
}
