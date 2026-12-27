/**
 * 系统配置前端常量（与后端 com.soft.sys.constants.SystemConfigConstant 保持一致）。
 * 业务组件中不应再散落配置键、字典类型、状态值等魔法值。
 */

/** 消费侧配置键：仅保留代码中需要读取的键，其余配置项由 sys_config 表动态维护 */
export const SYSTEM_CONFIG_KEYS = {
  APP_NAME: 'app.name',
  APP_LOGO_TEXT: 'app.logoText',
  APP_SLOGAN: 'app.slogan',
  APP_FOOTER_TEXT: 'app.footerText',
  APP_WELCOME_TEXT: 'app.welcomeText'
} as const

/** 系统配置分组字典类型：value 为分组编码，label 为分组显示名 */
export const CONFIG_GROUP_DICT_TYPE = 'config_brand'

/** 智能问答默认标题（新建对话时使用，首条提问后后端自动替换为问题摘要） */
export const DIALOGUE_DEFAULT_TITLE = '新对话'

/** 菜单类型字典类型：value 为菜单类型编码，label 为显示名 */
export const MENU_TYPE_DICT = 'menu_type'

/** 菜单类型编码（与字典 menu_type 的 value 对应：1-模块，2-目录，3-菜单，4-按钮） */
export const MENU_TYPE = {
  MODULE: '1',
  DIRECTORY: '2',
  MENU: '3',
  BUTTON: '4'
} as const

/** 顶级菜单类型（无父级菜单）：仅模块；目录的父级为模块 */
export const TOP_LEVEL_MENU_TYPES: readonly string[] = [MENU_TYPE.MODULE]

/** 启停状态 */
export const STATUS_ENABLED = 1
export const STATUS_DISABLED = 0

/** 值类型 */
export const VALUE_TYPE_STRING = 'string'
export const VALUE_TYPE_NUMBER = 'number'
export const VALUE_TYPE_BOOLEAN = 'boolean'

/** 配置键格式与显示名长度上限 */
export const CONFIG_KEY_PATTERN = /^[a-zA-Z][a-zA-Z0-9._-]{0,99}$/
export const CONFIG_LABEL_MAX_LENGTH = 100

/** 文案中的系统名称占位符 */
export const NAME_PLACEHOLDER = '{name}'

/** 本地缓存键与默认兜底值 */
export const APP_CONFIG_STORAGE_KEY = 'radish_app_config'
export const DEFAULT_APP_NAME = '萝卜系统'
export const DEFAULT_LOGO_TEXT = '萝'

/** 生成默认品牌配置值，appName 由 .env 或内置默认值提供 */
export function createDefaultConfigValues(appName: string): Record<string, string> {
  return {
    [SYSTEM_CONFIG_KEYS.APP_NAME]: appName,
    [SYSTEM_CONFIG_KEYS.APP_LOGO_TEXT]: '',
    [SYSTEM_CONFIG_KEYS.APP_SLOGAN]: '高效 · 安全 · 易用的后台管理系统',
    [SYSTEM_CONFIG_KEYS.APP_FOOTER_TEXT]: `© 2024 ${NAME_PLACEHOLDER} - 后台管理系统`,
    [SYSTEM_CONFIG_KEYS.APP_WELCOME_TEXT]: `欢迎登录${NAME_PLACEHOLDER}，开始今天的工作。`
  }
}
