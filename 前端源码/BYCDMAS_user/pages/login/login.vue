<template>
  <view class="page">
    <view class="tab-row" v-if="mode !== 'reset'">
      <text class="tab" :class="{on: mode==='login'}" @click="switchMode('login')">登录</text>
      <text class="split">|</text>
      <text class="tab" :class="{on: mode==='reg'}" @click="switchMode('reg')">注册</text>
    </view>
    <view class="tab-row" v-else>
      <text class="tab on">重置密码</text>
    </view>

    <view class="card">
      <view class="label">手机号</view>
      <input class="ipt" type="number" maxlength="11" placeholder="请输入您的手机号" v-model="phone" />

      <template v-if="mode !== 'login'">
        <view class="label">验证码</view>
        <view class="code-row">
          <input class="ipt code-ipt" type="number" maxlength="6" placeholder="请输入验证码" v-model="code" />
          <text class="get-code" @click="getCode">{{ countdown > 0 ? countdown + 's后重发' : '获取验证码' }}</text>
        </view>
      </template>

      <template v-if="mode !== 'reset'">
        <view class="label">密码</view>
        <input class="ipt" type="password" maxlength="20" placeholder="请输入密码（8-20位）" v-model="password" />

        <view class="agree-row" @click="agreed = !agreed">
          <view class="circle" :class="{on: agreed}">{{ agreed ? '✓' : '' }}</view>
          <text>我已阅读并同意<text class="link" @click.stop="goUser">用户服务协议</text>与<text class="link" @click.stop="goPrivacy">隐私条款</text></text>
        </view>
      </template>

      <template v-else>
        <view class="label">新密码</view>
        <input class="ipt" type="password" maxlength="20" placeholder="请输入新密码（8-20位）" v-model="newPassword" />
      </template>

      <view class="login-btn" :class="{disabled: loading}" @click="doSubmit">
        {{ mode === 'login' ? '登 录' : (mode === 'reg' ? '注 册' : '确认重置') }}
      </view>

      <view class="link-row">
        <text class="link-item" v-if="mode === 'login'" @click="openReset">忘记密码？</text>
        <text class="link-item" v-if="mode === 'reset'" @click="switchMode('login')">返回登录</text>
      </view>
    </view>
  </view>
</template>

<script>
import { sendSms, login, register, resetPassword } from '@/api/index.js'
import { saveLogin } from '@/utils/request.js'

export default {
  data() {
    return {
      mode: "login",
      phone: "",
      code: "",
      password: "",
      newPassword: "",
      agreed: false,
      countdown: 0,
      timer: null,
      loading: false
    }
  },
  computed: {
    canSubmit() {
      if (!/^1\d{10}$/.test(this.phone)) return false
      if (this.mode === 'reset') return this.code.length === 6 && this.newPassword.length >= 8
      if (this.password.length < 8) return false
      if (this.mode === 'reg' && this.code.length !== 6) return false
      return this.agreed
    }
  },
  methods: {
    switchMode(mode) {
      this.mode = mode
      this.code = ""
      this.password = ""
      this.newPassword = ""
    },
    openReset() {
      this.mode = 'reset'
      this.code = ""
      this.newPassword = ""
    },
    getCode() {
      if (!/^1\d{10}$/.test(this.phone)) {
        return uni.showToast({ title: "请输入正确的手机号", icon: "none" })
      }
      if (this.countdown > 0) return
      const scene = this.mode === 'reset' ? 'RESET' : 'REGISTER'
      sendSms(this.phone, scene).then(() => {
        uni.showToast({ title: "验证码已发送", icon: "none" })
        this.countdown = 60
        this.timer = setInterval(() => {
          this.countdown--
          if (this.countdown <= 0) clearInterval(this.timer)
        }, 1000)
      }).catch(() => {})
    },
    doSubmit() {
      if (this.loading) return
      if (!/^1\d{10}$/.test(this.phone)) return uni.showToast({ title: "请输入正确的手机号", icon: "none" })

      if (this.mode === 'reset') {
        if (this.code.length !== 6) return uni.showToast({ title: "请输入 6 位验证码", icon: "none" })
        if (this.newPassword.length < 8) return uni.showToast({ title: "新密码至少 8 位", icon: "none" })
        this.loading = true
        resetPassword(this.phone, this.code, this.newPassword).then(() => {
          uni.showToast({ title: "密码已重置，请重新登录", icon: "success" })
          setTimeout(() => { this.switchMode('login') }, 800)
        }).catch(() => {}).finally(() => { this.loading = false })
        return
      }

      if (this.password.length < 8) return uni.showToast({ title: "密码至少 8 位", icon: "none" })
      if (this.mode === 'reg' && this.code.length !== 6) return uni.showToast({ title: "请输入 6 位验证码", icon: "none" })
      if (!this.agreed) return uni.showToast({ title: "请先勾选同意协议", icon: "none" })

      this.loading = true
      const task = this.mode === 'login'
        ? login(this.phone, this.password)
        : register(this.phone, this.code, this.password)

      task.then((data) => {
        saveLogin(data)
        uni.showToast({ title: this.mode === 'login' ? "登录成功" : "注册成功", icon: "success" })
        setTimeout(() => {
          uni.switchTab({ url: '/pages/index/index' })
        }, 600)
      }).catch(() => {}).finally(() => {
        this.loading = false
      })
    },
    goUser() { uni.navigateTo({ url: "/pages/agreement/agreement" }) },
    goPrivacy() { uni.navigateTo({ url: "/pages/privacy/privacy" }) }
  },
  onUnload() { if (this.timer) clearInterval(this.timer) }
}
</script>

<style scoped lang="scss">
.page{
  min-height:100vh;
  background:linear-gradient(#b8e0ff,#f0f9ff);
  padding:30rpx;
}
.tab-row{
  display:flex;
  align-items:center;
  margin-bottom:30rpx;
  .tab{ font-size:40rpx; font-weight:bold; color:#333; }
  .on{ color:#007aff; }
  .split{ margin:0 20rpx; color:#ccc; }
}
.card{
  background:#fff;
  border-radius:24rpx;
  padding:40rpx 30rpx;
  .label{ font-size:28rpx; font-weight:bold; margin:20rpx 0 16rpx; }
  .ipt{
    background:#f5f6f8;
    border-radius:40rpx;
    padding:24rpx 30rpx;
    font-size:28rpx;
  }
  .code-row{
    display:flex;
    align-items:center;
    .code-ipt{ flex:1; }
    .get-code{
      color:#007aff;
      font-size:28rpx;
      margin-left:20rpx;
      flex-shrink:0;
    }
  }
  .agree-row{
    display:flex;
    align-items:center;
    margin-top:30rpx;
    font-size:24rpx;
    color:#666;
    .circle{
      width:36rpx;
      height:36rpx;
      border:2rpx solid #ccc;
      border-radius:50%;
      margin-right:12rpx;
      display:flex;
      align-items:center;
      justify-content:center;
      font-size:24rpx;
      color:#fff;
      flex-shrink:0;
    }
    .on{ background:#007aff; border-color:#007aff; }
    .link{ color:#c8862a; }
  }
  .login-btn{
    margin-top:40rpx;
    background:#8ec5f7;
    color:#fff;
    text-align:center;
    padding:26rpx 0;
    border-radius:40rpx;
    font-size:32rpx;
  }
  .disabled{ opacity:.8; }
  .link-row{
    text-align:center;
    margin-top:24rpx;
    .link-item{ color:#007aff; font-size:26rpx; }
  }
}
</style>
