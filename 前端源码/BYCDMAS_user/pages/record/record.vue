<template>
  <view class="page">
    <view class="title">挂号记录</view>

    <view class="empty-box" v-if="!logged">
      <view class="empty-icon">📋</view>
      <view class="empty-text">您还未登录，还没有挂号记录哦~</view>
      <button class="login-btn" @click="goLogin">去登录</button>
    </view>

    <template v-else>
      <view class="filter-row">
        <view class="filter-item" :class="{on: status === null}" @click="changeStatus(null)">
          全部<text class="count" v-if="stat.total">{{ stat.total }}</text>
        </view>
        <view class="filter-item" :class="{on: status === 1}" @click="changeStatus(1)">
          待就诊<text class="count" v-if="stat.pending">{{ stat.pending }}</text>
        </view>
        <view class="filter-item" :class="{on: status === 4}" @click="changeStatus(4)">
          已退号<text class="count" v-if="stat.cancelled">{{ stat.cancelled }}</text>
        </view>
        <view class="filter-item" :class="{on: status === 5}" @click="changeStatus(5)">
          已违约<text class="count" v-if="stat.noShow">{{ stat.noShow }}</text>
        </view>
      </view>

      <view class="list">
        <view class="card" v-for="item in records" :key="item.id" @click="goDetail(item)">
          <view class="card-head">
            <text class="hosp">{{ item.hospitalName || '医院' }}</text>
            <text class="status">{{ item.statusDesc }}</text>
          </view>
          <view class="row">{{ item.deptName || '' }} {{ item.doctorName || '' }} {{ item.doctorTitle || '' }}</view>
          <view class="row">{{ item.visitDate }} {{ item.weekday }} {{ item.periodDesc }} {{ item.timeSlot }}</view>
          <view class="row">
            <text>就诊人：{{ item.visitPersonName || '-' }}</text>
            <text class="queue">序号 {{ item.queueNo }}</text>
          </view>
          <view class="row" v-if="item.pickupCode">取号密码：<text class="code">{{ item.pickupCode }}</text></view>
          <view class="row">挂号费：¥{{ ((item.feeCent || 0) / 100).toFixed(2) }}</view>
          <view class="actions" v-if="item.canCancel">
            <text class="cancel" @click.stop="cancel(item)">退号</text>
          </view>
        </view>

        <view class="empty" v-if="!loading && records.length === 0">暂无挂号记录</view>
        <view class="empty" v-if="loading">加载中...</view>
      </view>
    </template>
  </view>
</template>

<script>
import { myAppointments, appointmentStat, cancelAppointment } from '@/api/index.js'
import { isLogin } from '@/utils/request.js'

export default {
  data() {
    return {
      logged: false,
      status: null,
      records: [],
      stat: {},
      loading: false
    }
  },
  onShow() {
    this.logged = isLogin()
    if (this.logged) this.load()
  },
  onPullDownRefresh() {
    if (!this.logged) {
      uni.stopPullDownRefresh()
      return
    }
    this.load().finally(() => uni.stopPullDownRefresh())
  },
  methods: {
    load() {
      if (this.loading) return Promise.resolve()
      const self = this
      self.loading = true
      return myAppointments(self.status, 1, 50).then(function(res) {
        self.records = (res && res.records) || []
        return appointmentStat().catch(function() { return {} })
      }).then(function(stat) {
        self.stat = stat || {}
      }).catch(function() {}).finally(function() {
        self.loading = false
      })
    },
    changeStatus(status) {
      this.status = status
      this.load()
    },
    goDetail(item) {
      uni.navigateTo({ url: '/pages/appointment/detail?id=' + item.id })
    },
    goLogin() {
      uni.navigateTo({ url: "/pages/login/login" })
    },
    cancel(item) {
      const self = this
      uni.showModal({
        title: '确认退号',
        content: '退号后该号源将释放，确定要退号吗？',
        success: function(res) {
          if (!res.confirm) return
          cancelAppointment(item.id, '用户主动退号').then(function() {
            uni.showToast({ title: '退号成功', icon: 'success' })
            self.load()
          }).catch(function() {})
        }
      })
    }
  }
}
</script>

<style scoped lang="scss">
.page{
  background: linear-gradient(#b8e0ff,#f0f9ff);
  min-height: 100vh;
  padding-bottom: 120rpx;
}
.title{ text-align:center; font-size:36rpx; font-weight:bold; padding:30rpx 0; }
.filter-row{
  display:flex; margin:0 30rpx 20rpx; background:#fff;
  border-radius:16rpx; padding:20rpx 10rpx;
  .filter-item{
    flex:1; text-align:center; font-size:26rpx; color:#333;
    &.on{ color:#007aff; font-weight:bold; }
    .count{ font-size:22rpx; margin-left:4rpx; color:#999; }
  }
}
.list{
  padding:0 20rpx;
  .card{
    background:#fff; border-radius:16rpx; padding:24rpx; margin-bottom:20rpx;
    .card-head{ display:flex; justify-content:space-between; margin-bottom:12rpx; }
    .hosp{ font-size:30rpx; font-weight:bold; }
    .status{ font-size:26rpx; color:#007aff; }
    .row{ font-size:26rpx; color:#666; margin:6rpx 0; display:flex; justify-content:space-between; }
    .queue{ color:#333; }
    .code{ color:#ff7900; font-weight:bold; }
    .actions{ text-align:right; margin-top:12rpx; .cancel{ color:#ff4d4f; font-size:28rpx; } }
  }
  .empty{ text-align:center; color:#999; padding:80rpx 0; font-size:28rpx; }
}
.empty-box{
  margin-top:160rpx; display:flex; flex-direction:column; align-items:center;
  .empty-icon{ font-size:160rpx; color:#88b8ff; }
  .empty-text{ font-size:30rpx; color:#666; margin:30rpx 0 60rpx; }
  .login-btn{ width:600rpx; background:#0099dd; color:#fff; border-radius:40rpx; }
}
</style>
