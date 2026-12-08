// @UseGuards(SessionGuard) → Bearer 토큰 확인. 실패는 401 unauthorized, 통과하면 @UserId()·@SessionId()
import { type CanActivate, createParamDecorator, type ExecutionContext, Injectable } from '@nestjs/common'
import type { Request } from 'express'
import { ApiError } from '../common/api-error'
import { type Auth, SessionService } from './session.service'

type AuthedRequest = Request & { auth?: Auth }

@Injectable()
export class SessionGuard implements CanActivate {
  constructor(private readonly sessions: SessionService) {}

  async canActivate(ctx: ExecutionContext): Promise<boolean> {
    const req = ctx.switchToHttp().getRequest<AuthedRequest>()
    const m = /^Bearer ([A-Za-z0-9_-]{43})$/.exec(req.headers.authorization ?? '')
    const auth = m ? await this.sessions.authenticate(m[1]!) : null
    if (!auth) throw new ApiError(401, 'unauthorized')
    req.auth = auth
    return true
  }
}

const authOf = (ctx: ExecutionContext) => {
  const a = ctx.switchToHttp().getRequest<AuthedRequest>().auth
  if (!a) throw new Error('SessionGuard 없이 @UserId·@SessionId를 썼다')
  return a
}

export const UserId = createParamDecorator((_: unknown, ctx) => authOf(ctx).userId)
export const SessionId = createParamDecorator((_: unknown, ctx) => authOf(ctx).sessionId)
