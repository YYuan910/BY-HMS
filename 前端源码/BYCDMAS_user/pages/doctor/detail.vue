<template>
  <view class="page" v-if="doctor">
    <view class="head">
      <image class="avatar" :src="doctor.avatarUrl || '/static/c1.png'" mode="aspectFill"></image>
      <view class="info">
        <view class="name">{{ doctor.doctorName }} <text class="title">{{ doctor.titleName }}</text></view>
        <view class="sub">{{ doctor.hospitalName || '' }} {{ doctor.deptName || '' }}</view>
        <view class="sub" v-if="doctor.specialty">擅长：{{ doctor.specialty }}</view>
        <view class="fee" v-if="doctor.regFeeCent !== null && doctor.regFeeCent !== undefined">
          挂号费 ¥{{ (doctor.regFeeCent / 100).toFixed(2) }}
        </view>
      </view>
    </view>

    <view class="card">
      <view class="card-title">医生简介</view>
      <view class="text" v-if="doctor.intro">{{ doctor.intro }}</view>
      <view class="text tip" v-else>暂无简介</view>
    </view>

    <view class="card">
      <view class="card-title">出诊排班</view>
      <view class="day-tabs" v-if="days.length">
        <scroll-view scroll-x>
          <text class="day" :class="{on: activeDay === i}" v-for="(d, i) in days" :key="d.workDate"
                @click="selectDay(i)">
            {{ d.workDate.substring(5) }} {{ d.weekday }}
          </text>
        </scroll-view>
      </view>
      <view class="text tip" v-if="!days.length">近 7 天暂无排班</view>

      <view class="schedule" v-for="s in currentSchedules" :key="s.id" @click="selectSchedule(s)">
        <view class="s-left">
          <view class="s-period">{{ s.periodName }} {{ s.timeSlot || '' }}</view>
          <view class="s-dept">{{ s.deptName }}</view>
        </view>
        <view class="s-right">
          <text class="s-fee">¥{{ s.regFeeYuan }}</text>
          <text class="s-remain">余 {{ s.remainingCount }}</text>
        </view>
      </view>

      <view class="slot-box" v-if="selectedSchedule">
        <view class="slot-title">{{ selectedSchedule.periodName }} 时段</view>
        <view class="slot-grid">
          <text class="slot" :class="{on: selectedSlotId === s.id, disabled: !s.available || s.expired}"
                v-for="s in slots" :key="s.id" @click="selectSlot(s)">{{ s.timeRange }}</text>
        </view>
        <view class="text tip" v-if="slots.length === 0">该排班暂无可约时段</view>
        <view class="text tip" v-else-if="allExpired">该排班时段已全部过期</view>
      </view>
    </view>

    <view class="card">
      <view class="card-title">
        就诊评价
        <text class="score" v-if="summary && summary.total">评分 {{ summary.averageScore }} · {{ summary.total }} 条</text>
      </view>
      <view class="review" v-for="r in reviews" :key="r.id">
        <view class="r-head">
          <text class="r-name">{{ r.anonymous ? '匿名用户' : (r.patientName || '用户') }}</text>
          <text class="r-score">{{ r.score }} 分</text>
        </view>
        <view class="r-content">{{ r.content }}</view>
        <view class="r-time">{{ formatTime(r.createdAt) }}</view>
      </view>
      <view class="text tip" v-if="reviews.length === 0">暂无评价</view>
    </view>

    <view class="actions">
      <view class="btn primary" @click="book">预约挂号</view>
    </view>
  </view>
  <view class="loading" v-else>加载中...</view>
</template>

<script>
import {
  getDoctor, doctorSchedules, scheduleSlots, createAppointment,
  listVisitPersons, reviewSummary, doctorReviews
} from '@/api/index.js'
import { isLogin } from '@/utils/request.js'

export default {
  data() {
    return {
      id: null,
      doctor: null,
      days: [],
      activeDay: 0,
      selectedSchedule: null,
      slots: [],
      selectedSlotId: null,
      summary: null,
      reviews: []
    }
  },
  computed: {
    currentSchedules() {
      var day = this.days[this.activeDay]
      return (day && day.schedules) || []
    },
    allExpired() {
      if (!this.slots.length) return false
      for (var i = 0; i < this.slots.length; i++) {
        if (!this.slots[i].expired) return false
      }
      return true
    }
  },
  onLoad(options) {
    this.id = options.id
    this.load()
  },
  methods: {
    load() {
      const self = this
      getDoctor(self.id).then(function(d) {
        self.doctor = d
      }).catch(function() {})
      doctorSchedules(self.id).then(function(res) {
        self.days = (res && res.days) || []
        // 默认选中今天或之后的第一天
        const today = new Date()
        today.setHours(0, 0, 0, 0)
        let idx = 0
        for (let i = 0; i < self.days.length; i++) {
          const d = new Date(String(self.days[i].workDate).replace(/-/g, '/')).getTime()
          if (!isNaN(d) && d >= today.getTime()) {
            idx = i
            break
          }
        }
        self.activeDay = idx
      }).catch(function() {})
      reviewSummary({ doctorId: self.id }).then(function(s) {
        self.summary = s
      }).catch(function() {})
      doctorReviews(self.id, 1, 5).then(function(res) {
        self.reviews = (res && res.records) || []
      }).catch(function() {})
    },
    selectDay(i) {
      this.activeDay = i
      this.selectedSchedule = null
      this.selectedSlotId = null
      this.slots = []
    },
    selectSchedule(s) {
      const self = this
      self.selectedSchedule = s
      self.selectedSlotId = null
      const workDate = s.workDate || (self.days[self.activeDay] && self.days[self.activeDay].workDate)
      scheduleSlots(s.id).then(function(list) {
        const now = Date.now()
        self.slots = (list || []).map(function(slot) {
          const start = self.toTimestamp(workDate, slot.startTime)
          return Object.assign({}, slot, {
            // 已经开始的时段不能再约，留 10 分钟缓冲
            expired: start > 0 && start <= now + 10 * 60 * 1000
          })
        })
      }).catch(function() {})
    },
    toTimestamp(workDate, startTime) {
      if (!workDate || !startTime) return 0
      const d = String(workDate).replace(/-/g, '/')
      const t = String(startTime).length === 5 ? startTime + ':00' : startTime
      const ts = new Date(d + ' ' + t).getTime()
      return isNaN(ts) ? 0 : ts
    },
    selectSlot(s) {
      if (!s.available || s.expired) return
      this.selectedSlotId = s.id
    },
    book() {
      if (!isLogin()) {
        return uni.navigateTo({ url: '/pages/login/login' })
      }
      if (!this.selectedSlotId) {
        return uni.showToast({ title: '请先选择就诊时段', icon: 'none' })
      }
      const self = this
      listVisitPersons().then(function(persons) {
        if (!persons || persons.length === 0) {
          return uni.showToast({ title: '请先在个人中心添加就诊人', icon: 'none' })
        }
        const names = persons.map(function(p) {
          return p.personName + '（' + p.idCardMask + '）'
        })
        uni.showActionSheet({
          itemList: names,
          success: function(res) {
            const person = persons[res.tapIndex]
            createAppointment(self.selectedSlotId, person.id).then(function(appt) {
              uni.showModal({
                title: '预约成功',
                content: '预约单号：' + appt.appointmentNo + '\n就诊序号：' + appt.queueNo + '\n取号密码：' + appt.pickupCode,
                showCancel: false,
                success: function() {
                  uni.switchTab({ url: '/pages/record/record' })
                }
              })
            }).catch(function() {})
          }
        })
      }).catch(function() {})
    },
    formatTime(v) {
      return v ? String(v).replace('T', ' ').substring(0, 16) : ''
    }
  }
}
</script>

<style scoped lang="scss">
.page{ background:#f5f6f8; min-height:100vh; padding-bottom:160rpx; }
.head{ display:flex; background:#fff; padding:30rpx;
  .avatar{ width:140rpx; height:140rpx; border-radius:50%; margin-right:24rpx; flex-shrink:0; }
  .info{ flex:1;
    .name{ font-size:36rpx; font-weight:bold; .title{ font-size:26rpx; color:#666; font-weight:normal; margin-left:10rpx; } }
    .sub{ font-size:26rpx; color:#666; margin-top:8rpx; }
    .fee{ font-size:26rpx; color:#ff7900; margin-top:8rpx; }
  }
}
.card{ background:#fff; margin:20rpx; border-radius:16rpx; padding:24rpx;
  .card-title{ font-size:30rpx; font-weight:bold; margin-bottom:16rpx; display:flex; justify-content:space-between; align-items:center;
    .score{ font-size:24rpx; color:#ff7900; font-weight:normal; }
  }
  .text{ font-size:26rpx; color:#333; line-height:1.7; &.tip{ color:#999; } }
  .day-tabs{ margin-bottom:16rpx;
    .day{ display:inline-block; padding:12rpx 22rpx; margin-right:12rpx; background:#f5f6f8; border-radius:30rpx; font-size:24rpx; color:#333;
      &.on{ background:#e6f2ff; color:#007aff; } }
  }
  .schedule{ display:flex; justify-content:space-between; padding:18rpx 0; border-bottom:1rpx solid #f2f2f2;
    .s-period{ font-size:28rpx; }
    .s-dept{ font-size:24rpx; color:#999; margin-top:4rpx; }
    .s-right{ text-align:right; }
    .s-fee{ font-size:28rpx; color:#ff7900; display:block; }
    .s-remain{ font-size:24rpx; color:#666; }
  }
  .slot-box{ margin-top:16rpx;
    .slot-title{ font-size:26rpx; color:#666; margin-bottom:12rpx; }
    .slot-grid{ display:grid; grid-template-columns:repeat(3,1fr); gap:14rpx;
      .slot{ text-align:center; padding:14rpx 0; background:#f5f6f8; border-radius:10rpx; font-size:24rpx;
        &.on{ background:#e6f2ff; color:#007aff; border:1rpx solid #007aff; }
        &.disabled{ color:#ccc; } }
    }
  }
  .review{ padding:16rpx 0; border-bottom:1rpx solid #f2f2f2;
    .r-head{ display:flex; justify-content:space-between; }
    .r-name{ font-size:26rpx; color:#333; }
    .r-score{ font-size:26rpx; color:#ff7900; }
    .r-content{ font-size:26rpx; color:#333; margin-top:8rpx; }
    .r-time{ font-size:22rpx; color:#bbb; margin-top:6rpx; }
  }
}
.actions{ position:fixed; left:0; right:0; bottom:0; padding:20rpx 30rpx; background:#fff;
  .btn.primary{ background:#007aff; color:#fff; text-align:center; padding:22rpx 0; border-radius:40rpx; font-size:30rpx; }
}
.loading{ text-align:center; color:#999; padding:200rpx 0; }
</style>
