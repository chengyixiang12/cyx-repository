export interface GetSecretKeyListDTO {
  pageNum: number;
  pageSize: number;
  type?: number | null;
  secretType?: string | null;
  status?: number | null;
}

/** 密钥状态（对应字典 status） */
export const SECRET_KEY_STATUS = {
  ENABLE: 1,
  DISABLE: 0
} as const

export interface UpdateSecretKeyStatusDTO {
  id: string;
  status: number;
}

export interface EditSecretKeyDTO {
  id: string;
  type: number;
  description?: string;
}

export interface GenerateKeyDTO {
  type: number;
  secretType: string;
  description?: string;
}

export const SECRET_TYPE_MAP: Record<string, string> = {
  '1': 'RSA',
  '2': 'AES'
}

export const SECRET_TYPE_OPTIONS = [
  { value: '1', label: 'RSA（非对称）' },
  { value: '2', label: 'AES（对称）' }
]

export interface SysSecretKeyVO {
  id: string;
  type: number;
  secretType: string;
  description: string;
  status: number;
  updateBy: string;
  updateTime: string;
}

/** 获取密钥请求参数（password 为登录公钥加密后的密文） */
export interface GetSecretKeyDTO {
  id: string;
  password: string;
}

/** 密钥详情（校验登录密码通过后返回的明文） */
export interface SecretKeyDetailVO {
  secretType: string;
  publicKey: string | null;
  privateKey: string | null;
}
