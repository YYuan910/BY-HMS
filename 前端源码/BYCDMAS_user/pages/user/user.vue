<template>
  <view class="page">
    <view class="user-head">
      <image class="avatar" v-if="account.avatarUrl" :src="account.avatarUrl" mode="aspectFill" @click="onAvatar"></image>
      <view class="avatar" v-else @click="onAvatar">☃️</view>
      <view class="user-info" @click="onHead">
        <!-- 这里显示账号昵称，不是实名信息里的真实姓名 -->
        <view class="u-name">{{ logged ? (account.nickname || profile.realName || '用户') : '点击登录' }}</view>
        <view class="u-tip">{{ logged ? (account.phone || '') : '登录后可预约、查看记录' }}</view>
      </view>
    </view>

    <!-- 黑名单提示（占位，等后端接口） -->
    <view class="blacklist" v-if="blacklistEndAt">
      您已被列入预约黑名单，{{ blacklistEndAt }} 后自动解除
    </view>

    <view class="card" v-if="logged">
      <view class="card-title">实名信息</view>
      <view class="card-body" v-if="profile.patientId">
        <text>姓名：{{ profile.realName }}</text>
        <text>身份证：{{ profile.idCardMask }}</text>
        <text>状态：{{ profile.verifyStatusDesc }}</text>
      </view>
      <view class="card-body" v-else>
        <text class="tip">尚未实名，预约前请先完成实名认证</text>
        <view class="btn-small" @click="openVerify">去实名</view>
      </view>
    </view>

    <view class="menu-grid">
      <view class="menu-item" v-for="item in menuList" :key="item.id" @click="clickMenu(item)">
        <view class="menu-icon">
          <image v-if="item.icon" :src="item.icon" mode="aspectFit"></image>
          <text v-else class="menu-emoji">{{ item.emoji }}</text>
        </view>
        <view class="menu-name">{{ item.name }}</view>
      </view>
    </view>

    <view class="mask" v-if="verifyOpen" @click="verifyOpen = false"></view>
    <view class="dialog" v-if="verifyOpen">
      <view class="d-title">实名认证</view>
      <input class="d-ipt" v-model="verifyForm.realName" placeholder="真实姓名" />
      <input class="d-ipt" v-model="verifyForm.idCard" placeholder="18 位身份证号" maxlength="18" />
      <view class="d-actions">
        <text class="d-cancel" @click="verifyOpen = false">取消</text>
        <text class="d-ok" @click="submitVerify">提交</text>
      </view>
    </view>
  </view>
</template>

<script>
import {
  getProfile, getAccount, verifyRealName, getBlacklistStatus,
  uploadFile, updateAvatar
} from '@/api/index.js'
import { isLogin } from '@/utils/request.js'

export default {
  data() {
    return {
      logged: false,
      account: {},
      profile: {},
      blacklistEndAt: '',
      verifyOpen: false,
      verifyForm: { realName: '', idCard: '' },
      menuList: [
        { id: 1, name: "就诊人", icon: "/static/u441.svg" },
        { id: 2, name: "挂号记录", icon: "/static/u433.svg" },
        { id: 4, name: "关于我们", icon: "/static/u446.svg" },
        { id: 5, name: "隐私协议", icon: "/static/u454.svg" },
        { id: 6, name: "用户协议", icon: "/static/u478.svg" },
        { id: 7, name: "设置", icon: "", emoji: "⚙️" }
      ]
    }
  },
  onShow() {
    this.logged = isLogin()
    this.account = uni.getStorageSync('account') || {}
    if (this.logged) {
      this.loadAccount()
      this.loadProfile()
      this.loadBlacklist()
    }
  },
  methods: {
    // 用服务端最新资料覆盖本地缓存，改了昵称/头像后回到本页能立刻看到
    loadAccount() {
      const self = this
      getAccount().then(function(vo) {
        if (!vo) return
        self.account = vo
        uni.setStorageSync('account', vo)
      }).catch(function() {})
    },
    loadBlacklist() {
      const self = this
      getBlacklistStatus().then(function(st) {
        if (st && st.banned && st.current && st.current.endAt) {
          self.blacklistEndAt = String(st.current.endAt).replace('T', ' ').substring(0, 16)
        } else {
          self.blacklistEndAt = ''
        }
      }).catch(function() {})
    },
    loadProfile() {
      const self = this
      getProfile().then(function(p) {
        self.profile = p || {}
      }).catch(function() {})
    },
    onHead() {
      if (!this.logged) uni.navigateTo({ url: "/pages/login/login" })
    },
    // 点头像：未登录先去登录；已登录则选图 -> 上传 MinIO -> 保存地址到账号
    onAvatar() {
      if (!this.logged) {
        uni.navigateTo({ url: "/pages/login/login" })
        return
      }
      const self = this
      uni.chooseImage({
        count: 1,
        sizeType: ['compressed'],
        sourceType: ['album', 'camera'],
        success(res) {
          const path = res.tempFilePaths[0]
          uni.showLoading({ title: '上传中', mask: true })
          uploadFile(path, 'avatar', 'public').then(function(up) {
            return updateAvatar(up.url)
          }).then(function(vo) {
            // account 存在本地缓存里，头部渲染读的是它，必须同步更新
            self.account = vo
            uni.setStorageSync('account', vo)
            uni.hideLoading()
            uni.showToast({ title: '头像已更新', icon: 'success' })
          }).catch(function() {
            uni.hideLoading()
          })
        }
      })
    },
    openVerify() {
      this.verifyForm = { realName: '', idCard: '' }
      this.verifyOpen = true
    },
    submitVerify() {
      const f = this.verifyForm
      if (!f.realName) return uni.showToast({ title: '请输入姓名', icon: 'none' })
      if (!/^\d{17}[\dXx]$/.test(f.idCard)) return uni.showToast({ title: '身份证号格式不正确', icon: 'none' })
      verifyRealName(f.realName, f.idCard).then(() => {
        this.verifyOpen = false
        uni.showToast({ title: '实名成功', icon: 'success' })
        this.loadProfile()
      }).catch(function() {})
    },
    clickMenu(item) {
      const urlMap = {
        "就诊人": "/pages/person/person",
        "挂号记录": "/pages/record/record",
        "关于我们": "/pages/about/about",
        "隐私协议": "/pages/privacy/privacy",
        "用户协议": "/pages/agreement/agreement",
        "设置": "/pages/settings/settings"
      }
      const url = urlMap[item.name]
      if (!url) return
      if (url.indexOf('/pages/record') === 0) {
        uni.switchTab({ url: url })
      } else {
        uni.navigateTo({ url: url })
      }
    }
  }
}
</script>

<style scoped lang="scss">
.page{ background: linear-gradient(#b8e0ff,#f0f9ff); min-height: 100vh; padding-bottom: 120rpx; }
.user-head{ display:flex; align-items:center; padding:40rpx 30rpx;
  .avatar{ width:120rpx; height:120rpx; border-radius:50%; background:#fff; display:flex; align-items:center; justify-content:center; font-size:50rpx; overflow:hidden; }
  .user-info{ margin-left:24rpx; flex:1;
    .u-name{ font-size:36rpx; font-weight:bold; }
    .u-tip{ font-size:26rpx; color:#666; margin-top:8rpx; }
  }
}
.blacklist{ margin:0 20rpx 20rpx; background:#fff3f3; color:#ff4d4f; border-radius:16rpx; padding:20rpx 24rpx; font-size:26rpx; }
.card{ margin:0 20rpx 20rpx; background:#fff; border-radius:16rpx; padding:24rpx;
  .card-title{ font-size:30rpx; font-weight:bold; margin-bottom:16rpx; }
  .card-body{ font-size:26rpx; color:#333; text{ display:block; margin:6rpx 0; } .tip{ color:#999; } }
  .btn-small{ display:inline-block; margin-top:16rpx; background:#007aff; color:#fff; font-size:24rpx; padding:10rpx 28rpx; border-radius:30rpx; }
}
.menu-grid{ display:flex; flex-wrap:wrap; padding:20rpx;
  .menu-item{ width:25%; display:flex; flex-direction:column; align-items:center; margin-bottom:30rpx;
    .menu-icon{ width:96rpx; height:96rpx; background:#fff; border-radius:50%; display:flex; align-items:center; justify-content:center; box-shadow:0 4rpx 12rpx rgba(0,0,0,.06); image{ width:52rpx; height:52rpx; } .menu-emoji{ font-size:44rpx; line-height:1; } }
    .menu-name{ margin-top:12rpx; font-size:26rpx; color:#333; }
  }
}
.mask{ position:fixed; left:0; top:0; right:0; bottom:0; background:rgba(0,0,0,.4); z-index:10; }
.dialog{ position:fixed; left:60rpx; right:60rpx; top:30vh; background:#fff; border-radius:20rpx; padding:30rpx; z-index:20;
  .d-title{ font-size:32rpx; font-weight:bold; text-align:center; margin-bottom:24rpx; }
  .d-ipt{ background:#f5f6f8; border-radius:12rpx; padding:18rpx 24rpx; font-size:28rpx; margin-bottom:16rpx; }
  .d-actions{ display:flex; justify-content:space-between; margin-top:20rpx;
    .d-cancel{ color:#999; padding:16rpx 40rpx; }
    .d-ok{ color:#fff; background:#007aff; padding:16rpx 50rpx; border-radius:40rpx; }
  }
}
</style>
