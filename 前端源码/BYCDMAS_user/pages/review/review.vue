<template>
  <view class="page">
    <view class="card" v-if="loaded">
      <view class="title">就诊评价</view>
      <view class="appt-info" v-if="appointment">
        <text>{{ appointment.hospitalName }} {{ appointment.deptName }}</text>
        <text class="sub">{{ appointment.doctorName }} · {{ appointment.visitDate }} {{ appointment.timeSlot }}</text>
      </view>

      <view v-if="!eligible" class="empty">
        <text>{{ reasonMessage || '当前暂不可评价' }}</text>
        <view class="tags" v-if="existingReview">
          <text>已评价：{{ existingReview.score }} 星</text>
        </view>
      </view>

      <view v-else>
        <view class="field">
          <text class="label">整体评分</text>
          <view class="stars">
            <text v-for="n in 5" :key="n" class="star" :class="{ active: n <= score }" @click="score = n">★</text>
          </view>
        </view>

        <view class="field" v-if="tags.length">
          <text class="label">标签</text>
          <view class="tag-list">
            <text v-for="t in tags" :key="t.id" class="tag" :class="{ active: tagIds.indexOf(t.id) > -1 }" @click="toggleTag(t.id)">{{ t.tagName }}</text>
          </view>
        </view>

        <view class="field">
          <text class="label">评价内容</text>
          <textarea v-model="content" maxlength="500" placeholder="说说你的就诊体验（选填）" class="textarea" />
          <text class="count">{{ content.length }}/500</text>
        </view>

        <view class="field row">
          <text class="label">匿名评价</text>
          <switch :checked="anonymous" @change="onAnonymous" />
        </view>

        <view class="btn" @click="submit">提交评价</view>
      </view>
    </view>
    <view class="loading" v-else>加载中...</view>
  </view>
</template>

<script>
import { reviewContext, submitReview } from '@/api/index.js'

export default {
  data() {
    return {
      appointmentId: null,
      loaded: false,
      eligible: false,
      reasonMessage: '',
      deadline: '',
      appointment: null,
      existingReview: null,
      tags: [],
      score: 5,
      content: '',
      anonymous: false,
      tagIds: [],
      submitting: false
    }
  },
  onLoad(options) {
    this.appointmentId = options.appointmentId
    this.load()
  },
  methods: {
    load() {
      const self = this
      reviewContext(this.appointmentId).then(function(res) {
        self.eligible = !!(res && res.eligible)
        self.reasonMessage = (res && res.reasonMessage) || ''
        self.deadline = (res && res.deadline) || ''
        self.appointment = (res && res.appointment) || null
        self.existingReview = (res && res.existingReview) || null
        self.tags = (res && res.tags) || []
        self.loaded = true
      }).catch(function() {
        self.loaded = true
      })
    },
    toggleTag(id) {
      const i = this.tagIds.indexOf(id)
      if (i > -1) this.tagIds.splice(i, 1)
      else this.tagIds.push(id)
    },
    onAnonymous(e) {
      this.anonymous = e.detail.value
    },
    submit() {
      if (this.submitting) return
      if (!this.score) {
        uni.showToast({ title: '请选择评分', icon: 'none' })
        return
      }
      const self = this
      this.submitting = true
      submitReview({
        appointmentId: this.appointmentId,
        score: this.score,
        content: this.content.trim(),
        tagIds: this.tagIds,
        anonymous: this.anonymous
      }).then(function() {
        uni.showToast({ title: '评价成功', icon: 'success' })
        setTimeout(function() {
          uni.navigateBack()
        }, 800)
      }).catch(function() {}).finally(function() {
        self.submitting = false
      })
    }
  }
}
</script>

<style scoped lang="scss">
.page {
  min-height: 100vh;
  background: #f5f6f8;
  padding: 24rpx;
  box-sizing: border-box;
}
.card {
  background: #fff;
  border-radius: 20rpx;
  padding: 32rpx;
}
.title { font-size: 34rpx; font-weight: 600; color: #1f2937; margin-bottom: 20rpx; }
.appt-info {
  background: #f3f7f5;
  border-radius: 14rpx;
  padding: 20rpx;
  font-size: 26rpx;
  color: #374151;
  margin-bottom: 24rpx;
}
.appt-info .sub { display: block; margin-top: 8rpx; color: #6b7280; font-size: 24rpx; }
.field { margin-bottom: 28rpx; }
.field.row { display: flex; align-items: center; justify-content: space-between; }
.label { font-size: 28rpx; color: #374151; display: block; margin-bottom: 14rpx; }
.stars { display: flex; gap: 12rpx; }
.star { font-size: 54rpx; color: #d1d5db; }
.star.active { color: #f59e0b; }
.tag-list { display: flex; flex-wrap: wrap; gap: 14rpx; }
.tag {
  padding: 10rpx 22rpx;
  border-radius: 999rpx;
  background: #f3f4f6;
  color: #4b5563;
  font-size: 24rpx;
}
.tag.active { background: #dcfce7; color: #16a34a; }
.textarea {
  width: 100%;
  min-height: 200rpx;
  background: #f9fafb;
  border-radius: 14rpx;
  padding: 18rpx;
  box-sizing: border-box;
  font-size: 26rpx;
}
.count { display: block; text-align: right; color: #9ca3af; font-size: 22rpx; margin-top: 6rpx; }
.btn {
  height: 86rpx;
  line-height: 86rpx;
  text-align: center;
  border-radius: 999rpx;
  background: #22c55e;
  color: #fff;
  font-size: 30rpx;
}
.empty { padding: 40rpx 0; text-align: center; color: #6b7280; font-size: 26rpx; }
.loading { text-align: center; color: #9ca3af; padding-top: 160rpx; }
</style>
