<template>
  <view class="page" v-if="detail">
    <view class="head">
      <view class="status">{{ detail.statusDesc }}</view>
      <view class="no">{{ detail.appointmentNo }}</view>
      <view class="tip" v-if="progress && progress.tip">{{ progress.tip }}</view>
    </view>

    <view class="card">
      <view class="row"><text class="label">医院</text><text class="value">{{ detail.hospitalName || '-' }}</text></view>
      <view class="row" v-if="detail.hospitalAddress"><text class="label">地址</text><text class="value">{{ detail.hospitalAddress }}</text></view>
      <view class="row"><text class="label">科室</text><text class="value">{{ detail.deptName || '-' }}</text></view>
      <view class="row" v-if="detail.deptLocation"><text class="label">位置</text><text class="value">{{ detail.deptLocation }}</text></view>
      <view class="row"><text class="label">医生</text><text class="value">{{ detail.doctorName || '-' }} {{ detail.doctorTitle || '' }}</text></view>
      <view class="row"><text class="label">就诊人</text><text class="value">{{ detail.visitPersonName }} {{ detail.visitPersonIdCardMask }}</text></view>
      <view class="row"><text class="label">就诊时间</text><text class="value">{{ detail.visitDate }} {{ detail.weekday }} {{ detail.periodDesc }} {{ detail.timeSlot }}</text></view>
      <view class="row"><text class="label">就诊序号</text><text class="value">{{ detail.queueNo }}</text></view>
      <view class="row" v-if="detail.pickupCode"><text class="label">取号密码</text><text class="value code">{{ detail.pickupCode }}</text></view>
      <view class="row"><text class="label">挂号费</text><text class="value">¥{{ ((detail.feeCent || 0) / 100).toFixed(2) }}</text></view>
      <view class="row" v-if="detail.checkinAt"><text class="label">取号时间</text><text class="value">{{ formatTime(detail.checkinAt) }}</text></view>
      <view class="row" v-if="detail.cancelReason"><text class="label">退号原因</text><text class="value">{{ detail.cancelReason }}</text></view>
    </view>

    <view class="card" v-if="progress && progress.nodes && progress.nodes.length">
      <view class="card-title">预约进度</view>
      <view class="timeline">
        <view class="node" v-for="(n, i) in progress.nodes" :key="i" :class="n.state">
          <view class="dot"></view>
          <view class="node-body">
            <view class="node-title">{{ n.title }}</view>
            <view class="node-desc" v-if="n.description">{{ n.description }}</view>
            <view class="node-time" v-if="n.time">{{ formatTime(n.time) }}</view>
          </view>
        </view>
      </view>
    </view>

    <view class="actions">
      <view class="btn ghost" v-if="detail.canCancel" @click="cancel">退 号</view>
      <view class="btn primary" v-if="detail.canCheckin" @click="checkin">取 号</view>
      <view class="btn primary" v-if="detail.canReview" @click="review">去评价</view>
    </view>
  </view>

  <view class="loading" v-else>加载中...</view>
</template>

<script>
import { appointmentDetail, appointmentProgress, cancelAppointment, checkinAppointment } from '@/api/index.js'

export default {
  data() {
    return {
      id: null,
      detail: null,
      progress: null
    }
  },
  onLoad(options) {
    this.id = options.id
    this.load()
  },
  onPullDownRefresh() {
    this.load().finally(() => uni.stopPullDownRefresh())
  },
  methods: {
    load() {
      const self = this
      return Promise.all([
        appointmentDetail(self.id),
        appointmentProgress(self.id).catch(function() { return null })
      ]).then(function(results) {
        self.detail = results[0]
        self.progress = results[1]
      }).catch(function() {})
    },
    formatTime(v) {
      if (!v) return ''
      return String(v).replace('T', ' ').substring(0, 16)
    },
    checkin() {
      const self = this
      uni.showModal({
        title: '确认取号',
        content: '取号后请按就诊序号到诊室候诊',
        success: function(res) {
          if (!res.confirm) return
          checkinAppointment(self.id).then(function() {
            uni.showToast({ title: '取号成功', icon: 'success' })
            self.load()
          }).catch(function() {})
        }
      })
    },
    cancel() {
      const self = this
      uni.showModal({
        title: '确认退号',
        content: '退号后号源会释放，确定要退号吗？',
        success: function(res) {
          if (!res.confirm) return
          cancelAppointment(self.id, '用户主动退号').then(function() {
            uni.showToast({ title: '退号成功', icon: 'success' })
            self.load()
          }).catch(function() {})
        }
      })
    },
    review() {
      uni.navigateTo({ url: '/pages/review/review?appointmentId=' + this.id })
    }
  }
}
</script>

<style scoped lang="scss">
.page{
  min-height: 100vh;
  background: #f5f6f8;
  padding-bottom: 160rpx;
}
.head{
  background: linear-gradient(#b8e0ff,#e6f2ff);
  padding: 40rpx 30rpx;
  .status{ font-size: 40rpx; font-weight: bold; }
  .no{ font-size: 26rpx; color: #666; margin-top: 10rpx; }
  .tip{ font-size: 26rpx; color: #007aff; margin-top: 12rpx; }
}
.card{
  background: #fff;
  border-radius: 16rpx;
  margin: 20rpx;
  padding: 24rpx;
  .card-title{ font-size: 30rpx; font-weight: bold; margin-bottom: 20rpx; }
  .row{
    display: flex;
    padding: 10rpx 0;
    .label{ width: 150rpx; color: #999; font-size: 26rpx; flex-shrink: 0; }
    .value{ flex: 1; font-size: 26rpx; color: #333; }
    .code{ color: #ff7900; font-weight: bold; letter-spacing: 2rpx; }
  }
}
.timeline{
  padding-left: 10rpx;
  .node{
    display: flex;
    position: relative;
    padding-bottom: 30rpx;
    .dot{
      width: 16rpx; height: 16rpx; border-radius: 50%;
      background: #ddd; margin: 8rpx 20rpx 0 0; flex-shrink: 0;
    }
    .node-body{
      flex: 1;
      .node-title{ font-size: 28rpx; color: #333; }
      .node-desc{ font-size: 24rpx; color: #999; margin-top: 6rpx; }
      .node-time{ font-size: 22rpx; color: #bbb; margin-top: 4rpx; }
    }
    &.done .dot, &.active .dot{ background: #007aff; }
    &.done .node-title, &.active .node-title{ color: #007aff; }
  }
}
.actions{
  position: fixed;
  left: 0; right: 0; bottom: 0;
  display: flex;
  padding: 20rpx 30rpx;
  background: #fff;
  box-shadow: 0 -2rpx 10rpx rgba(0,0,0,.05);
  .btn{
    flex: 1;
    text-align: center;
    padding: 22rpx 0;
    border-radius: 40rpx;
    font-size: 30rpx;
    margin: 0 10rpx;
    &.primary{ background: #007aff; color: #fff; }
    &.ghost{ border: 1rpx solid #007aff; color: #007aff; }
  }
}
.loading{ text-align: center; color: #999; padding: 200rpx 0; font-size: 28rpx; }
</style>
