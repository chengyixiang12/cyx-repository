import { get } from '@/utils/http';
import type { PublicKeyVO } from '../types/auth';

/**
 * 获取加密公钥
 * @param type
 */
export async function getPublicKeyApi(): Promise<string> {
  const res = await get<PublicKeyVO>('/system/secretKey/getPublicKey', { flag: false});
  return res.data.publicKey;
}