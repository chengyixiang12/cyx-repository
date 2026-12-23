// 登录请求参数
export interface LoginDTO {
    username?: string;
    password?: string;
    loginMethod: string;
    uuid?: string;
    email?: string;
    emailCaptcha?: string;
    fingerprint?: string | null;
    deviceType?: string | null;
  }

  // 滑块验证码响应
  export interface SliderCaptchaVO {
    uuid: string;
    bgImage: string;
    pieceImage: string;
    pieceY: number;
    piecePadding: number;
    pieceWidth: number;
    pieceHeight: number;
    canvasWidth: number;
    canvasHeight: number;
  }

  // 登录页公告
  export interface LoginAnnouncementVO {
    title?: string | null;
    context?: string | null;
    publishTime?: string | null;
  }
  
  // 登录成功响应
  export interface LoginVO {
    token: string;
    // refreshToken?: string;
    // userInfo: {
    //   id: number;
    //   name: string;
    //   avatar?: string;
    //   // 其他用户信息...
    // };
  }

  export interface UserInfoVO {
    id: string;
    username: string | null;
    deptId?: number | null;
    nickname?: string | null;
    phone?: string | null;
    email?: string | null;
    avatar?: string | null;
    permissions?: Array<string>
  }