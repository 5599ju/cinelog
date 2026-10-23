import { postJson } from './http'

/** Miroir du record Java UserDto.UserResponse */
export interface User {
  id: number
  pseudo: string
  createdAt: string
}

/** Miroir du record Java UserDto.PseudoRequest */
interface PseudoRequest {
  pseudo: string
}


export function login(pseudo: string): Promise<User> {
  return postJson<PseudoRequest, User>('/api/user/login', { pseudo })
}


export function register(pseudo: string): Promise<User> {
  return postJson<PseudoRequest, User>('/api/user/register', { pseudo })
}


