// 메일 보내기 — 운영 = Gmail SMTP(587 STARTTLS), 테스트 = 메모리 메일함(GET /test/mailbox)
import { createTransport } from 'nodemailer'
import type { Config } from '../config'

export type Mail = { to: string; subject: string; text: string }

export abstract class Mailer {
  abstract send(mail: Mail): Promise<void>
}

export class SmtpMailer extends Mailer {
  private readonly transport
  private readonly from: string

  constructor(mail: NonNullable<Config['mail']>) {
    super()
    this.transport = createTransport({ host: mail.host, port: mail.port, secure: mail.port === 465, auth: { user: mail.user, pass: mail.pass } })
    this.from = `"증강연구소 Augment Lab" <${mail.from}>`
  }

  async send(mail: Mail) {
    await this.transport.sendMail({ from: this.from, ...mail })
  }
}

export class MemoryMailer extends Mailer {
  readonly sent: Mail[] = []

  async send(mail: Mail) {
    this.sent.push(mail)
  }

  last(to: string) {
    return this.sent.findLast((m) => m.to === to)
  }
}
