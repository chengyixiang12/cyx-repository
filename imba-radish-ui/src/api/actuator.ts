import { ComponentOverviewVO, MetricOverviewVO, TrendSeriesVO } from '@/types/actuator'
import { get } from '@/utils/http'

/**
 * 实时总览（后端读内存快照，不查库）
 */
export async function getMonitorOverviewApi(service?: string, instance?: string): Promise<MetricOverviewVO> {
  const res = await get<MetricOverviewVO>('/system/actuator/overview', {
    params: { service, instance },
    flag: true
  })
  return res.data
}

/**
 * 指标趋势
 * @param range 时间范围：15m/1h/6h/1d/7d/30d
 * @param metrics 指标标识，逗号分隔
 * @param service 服务名，为空取 radish-system
 * @param instance 实例标识，为空按服务聚合全部实例
 */
export async function getMonitorTrendApi(
  range: string,
  metrics: string,
  service?: string,
  instance?: string
): Promise<TrendSeriesVO[]> {
  const res = await get<TrendSeriesVO[]>('/system/actuator/trend', {
    params: { range, metrics, service, instance },
    flag: true
  })
  return res.data || []
}

/**
 * 有监控数据的服务列表
 */
export async function getMonitorServicesApi(): Promise<string[]> {
  const res = await get<string[]>('/system/actuator/services', { flag: true })
  return res.data || []
}

/**
 * 指定服务的实例列表
 */
export async function getMonitorInstancesApi(service: string): Promise<string[]> {
  const res = await get<string[]>('/system/actuator/instances', { params: { service }, flag: true })
  return res.data || []
}

/**
 * 组件当前状态与最近的状态变更
 */
export async function getMonitorComponentsApi(): Promise<ComponentOverviewVO> {
  const res = await get<ComponentOverviewVO>('/system/actuator/components', { flag: true })
  return res.data
}
