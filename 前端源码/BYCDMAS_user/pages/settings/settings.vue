<template>
  <view class="page">
    <view class="card">
      <view class="row" @click="changeAvatar">
        <text class="row-label">头像</text>
        <view class="row-right">
          <image class="avatar" v-if="account.avatarUrl" :src="account.avatarUrl" mode="aspectFill"></image>
          <view class="avatar avatar-empty" v-else>☃️</view>
          <text class="arrow">›</text>
        </view>
      </view>

      <view class="row" @click="openNickname">
        <text class="row-label">昵称</text>
        <view class="row-right">
          <text class="row-value">{{ account.nickname || '未设置' }}</text>
          <text class="arrow">›</text>
        </view>
      </view>

      <view class="row row-last">
        <text class="row-label">手机号</text>
        <view class="row-right">
          <text class="row-value">{{ account.phone || '' }}</text>
        </view>
      </view>
    </view>

    <view class="tip">头像和昵称会展示在个人中心，实名信息不受影响。</view>

    <view class="logout" @click="doLogout">退出登录</view>

    <view class="mask" v-if="nicknameOpen" @click="nicknameOpen = false"></view>
    <view class="dialog" v-if="nicknameOpen">
      <view class="d-title">修改昵称</view>
      <input class="d-ipt" v-model="nickname" placeholder="1-20 个字符" maxlength="20" />
      <view class="d-actions">
        <text class="d-cancel" @click="nicknameOpen = false">取消</text>
        <text class="d-ok" @click="saveNickname">保存</text>
      </view>
    </view>
  </view>
</template>

<script>
import { getAccount, updateProfile, uploadFile, updateAvatar, logout } from '@/api/index.js'
import { isLogin, clearLogin } from '@/utils/request.js'

export default {
  data() {
    return {
      account: {},
      nicknameOpen: false,
      nickname: ''
    }
  },
  onShow() {
    if (!isLogin()) {
      uni.navigateBack()
      return
    }
    this.load()
  },
  methods: {
    load() {
      // 先用缓存渲染，避免白屏
      this.account = uni.getStorageSync('account') || {}
      const self = this
      getAccount().then(function(vo) {
        if (!vo) return
        self.account = vo
        uni.setStorageSync('account', vo)
      }).catch(function() {})
    },
    // 换头像：选图 -> 上传到 MinIO 文件服务 -> 把返回的 url 存到账号
    changeAvatar() {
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
    openNickname() {
      this.nickname = this.account.nickname || ''
      this.nicknameOpen = true
    },
    saveNickname() {
      const n = (this.nickname || '').trim()
      if (!n) {
        uni.showToast({ title: '昵称不能为空', icon: 'none' })
        return
      }
      const self = this
      updateProfile(n).then(function(vo) {
        self.account = vo
        uni.setStorageSync('account', vo)
        self.nicknameOpen = false
        uni.showToast({ title: '昵称已更新', icon: 'success' })
      }).catch(function() {})
    },
    doLogout() {
      uni.showModal({
        title: '提示',
        content: '确定要退出登录吗？',
        success(res) {
          if (!res.confirm) return
          logout().catch(function() {}).finally(function() {
            clearLogin()
            uni.showToast({ title: '已退出登录', icon: 'none' })
            setTimeout(function() {
              uni.switchTab({ url: '/pages/user/user' })
            }, 600)
          })
        }
      })
    }
  }
}
</script>

<style scoped lang="scss">
.page{ background: linear-gradient(#b8e0ff,#f0f9ff); min-height: 100vh; padding: 30rpx 20rpx; box-sizing: border-box; }

.card{ background:#fff; border-radius:16rpx; padding:0 24rpx; }
.row{ display:flex; align-items:center; justify-content:space-between; padding:28rpx 0; border-bottom:1rpx solid #f0f1f3;
  .row-label{ font-size:30rpx; color:#333; }
  .row-right{ display:flex; align-items:center;
    .row-value{ font-size:28rpx; color:#888; max-width:420rpx; overflow:hidden; white-space:nowrap; text-overflow:ellipsis; }
    .arrow{ color:#c8c9cc; font-size:34rpx; margin-left:12rpx; }
    .avatar{ width:88rpx; height:88rpx; border-radius:50%; background:#f2f3f7; overflow:hidden; }
    .avatar-empty{ display:flex; align-items:center; justify-content:center; font-size:40rpx; }
  }
}
.row-last{ border-bottom:none; }

.tip{ font-size:24rpx; color:#7f8c9b; margin:20rpx 8rpx 0; line-height:1.6; }

.logout{ margin-top:60rpx; background:#fff; border-radius:16rpx; text-align:center; padding:28rpx 0; color:#ff4d4f; font-size:30rpx; }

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
