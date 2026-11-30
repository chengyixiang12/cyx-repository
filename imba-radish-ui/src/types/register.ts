export interface RegisterDTO {
    username: string
    nickname: string | null
    email: string
    password: string
    confirmPassword: string
    verificationCode: string
}