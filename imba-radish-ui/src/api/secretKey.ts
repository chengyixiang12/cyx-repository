import { PaginatedData } from '@/types/api';
import { GetSecretKeyListDTO, GenerateKeyDTO, SysSecretKeyVO, UpdateSecretKeyStatusDTO, EditSecretKeyDTO, GetSecretKeyDTO, SecretKeyDetailVO } from '@/types/secretKey';
import { del, post, put } from '@/utils/http'

/**
 * 获取密钥列表
 */
export async function getSecretKeyListApi(data: GetSecretKeyListDTO): Promise<PaginatedData<SysSecretKeyVO>> {
  const res = await post<PaginatedData<SysSecretKeyVO>>('/system/secretKey/list', data, { flag: true });
  return res.data;
}

/**
 * 生成密钥对
 * @param params 生成密钥参数（type=用途类型, secretType=算法类型）
 */
export async function generateKeyApi(params: GenerateKeyDTO): Promise<void> {
  await post('/system/secretKey/generateKey', params, { flag: true });
}

/**
 * 修改密钥状态（启用/停用）
 */
export async function updateSecretKeyStatusApi(data: UpdateSecretKeyStatusDTO): Promise<void> {
  await put('/system/secretKey/updateStatus', data, { flag: true });
}

/**
 * 获取密钥明文（需校验当前登录用户密码）
 */
export async function getSecretKeyDetailApi(data: GetSecretKeyDTO): Promise<SecretKeyDetailVO> {
  const res = await post<SecretKeyDetailVO>('/system/secretKey/getKey', data, { flag: true });
  return res.data;
}

/**
 * 编辑密钥（用途类型、描述）
 */
export async function editSecretKeyApi(data: EditSecretKeyDTO): Promise<void> {
  await put('/system/secretKey', data, { flag: true });
}

/**
 * 删除密钥
 */
export async function deleteSecretKeyApi(id: string): Promise<void> {
  await del('/system/secretKey', null, { flag: true, params: { id } });
}
