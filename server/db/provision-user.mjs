import { randomBytes, randomUUID, pbkdf2Sync } from 'node:crypto'
import { stdin, stdout } from 'node:process'

const [username, displayName, role, communityScope, staffId = ''] = process.argv.slice(2)
const roles = new Set([
  'platform_admin', 'institution_manager', 'community_social_worker', 'health_followup',
  'service_dispatcher', 'frontline_service', 'emergency_duty', 'data_analyst'
])
if (!username || !/^[A-Za-z0-9._-]{3,64}$/.test(username) || !displayName || !roles.has(role) || !communityScope) {
  console.error('用法：node server/db/provision-user.mjs <账号> <显示名> <角色> <* 或社区ID逗号列表>')
  console.error(`角色：${[...roles].join(', ')}`)
  process.exit(2)
}
if (communityScope !== '*' && !/^[A-Za-z0-9_-]+(?:,[A-Za-z0-9_-]+)*$/.test(communityScope)) {
  console.error('社区范围应为 * 或社区编号列表，例如 C01,C02')
  process.exit(2)
}
if (role === 'frontline_service' && !/^[A-Za-z0-9_-]{1,16}$/.test(staffId)) {
  console.error('一线服务人员账号必须关联服务人员编号，例如 ST0001')
  process.exit(2)
}
if (staffId && !/^[A-Za-z0-9_-]{1,16}$/.test(staffId)) {
  console.error('服务人员编号格式无效')
  process.exit(2)
}

async function readPassword() {
  stdout.write('请输入初始密码（输入时不回显）：')
  if (!stdin.isTTY || typeof stdin.setRawMode !== 'function') {
    const chunks = []
    for await (const chunk of stdin) chunks.push(chunk)
    return Buffer.concat(chunks).toString('utf8').trimEnd()
  }
  stdin.setRawMode(true)
  stdin.resume()
  return new Promise((resolve, reject) => {
    let value = ''
    const decoder = new TextDecoder()
    const onData = (chunk) => {
      for (const character of decoder.decode(chunk, { stream: true })) {
        if (character === '\u0003') { cleanup(); reject(new Error('已取消')); return }
        if (character === '\r' || character === '\n') { cleanup(); stdout.write('\n'); resolve(value); return }
        if (character === '\b' || character === '\u007f') value = [...value].slice(0, -1).join('')
        else value += character
      }
    }
    const cleanup = () => { stdin.off('data', onData); stdin.setRawMode(false); stdin.pause() }
    stdin.on('data', onData)
  })
}

const password = await readPassword()
if (password.length < 12) {
  console.error('初始密码至少需要 12 个字符。')
  process.exit(2)
}

const salt = randomBytes(16)
const derived = pbkdf2Sync(password, salt, 210_000, 32, 'sha256')
const hash = `pbkdf2-sha256$210000$${salt.toString('base64')}$${derived.toString('base64')}`
const quote = (value) => `'${String(value).replaceAll("'", "''")}'`
console.log(`INSERT INTO sys_user (id, username, display_name, password_hash, role_key, staff_id, community_scope, enabled) VALUES (${quote(randomUUID())}, ${quote(username)}, ${quote(displayName)}, ${quote(hash)}, ${quote(role)}, ${staffId ? quote(staffId) : 'NULL'}, ${quote(communityScope)}, 1);`)
