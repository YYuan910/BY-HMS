<template>
  <view class="page">
    <view class="head">
      <text class="title">{{ crossMode ? (deptId || '全部') + '医生' : (hospitalName || '医生列表') }}</text>
      <text class="search" @click="showSearch = !showSearch">搜索</text>
    </view>

    <view class="search-bar" v-if="showSearch">
      <input class="search-ipt" v-model="keyword" placeholder="医生姓名或擅长疾病" confirm-type="search" @confirm="reload" />
      <text class="search-btn" @click="reload">搜索</text>
    </view>

    <scroll-view class="dept-bar" scroll-x>
      <text class="dept-tag" :class="{on: !deptId}" @click="selectDept(null)">全部</text>
      <text class="dept-tag" :class="{on: deptId === d.id}" v-for="d in deptList" :key="d.id" @click="selectDept(d.id)">{{ d.deptName }}</text>
    </scroll-view>

    <view class="doc-list">
      <view class="doc-card" v-for="doc in doctorList" :key="doc.id" @click="goDetail(doc)">
        <image class="avatar" :src="doc.avatarUrl || '/static/c1.png'" mode="aspectFill"></image>
        <view class="doc-info">
          <view class="row1">
            <text class="d-name">{{ doc.doctorName }}</text>
            <text class="d-title">{{ doc.titleName }}</text>
          </view>
          <view class="dept">{{ doc.deptName || deptNameOf(doc.deptId) }}</view>
          <view class="good" v-if="doc.specialty">擅长：{{ doc.specialty }}</view>
          <view class="fee" v-if="doc.regFeeCent !== null && doc.regFeeCent !== undefined">
            挂号费 ¥{{ (doc.regFeeCent / 100).toFixed(2) }}
          </view>
        </view>
        <view class="book-btn" @click.stop="goDetail(doc)">预约</view>
      </view>
      <view class="empty" v-if="!loading && doctorList.length === 0">暂无可预约医生</view>
      <view class="empty" v-if="loading">加载中...</view>
    </view>

    <!-- 排班/时段选择 -->
    <view class="mask" v-if="panelOpen" @click="closePanel"></view>
    <view class="panel" v-if="panelOpen">
      <view class="panel-head">
        <text class="panel-title">{{ currentDoctor && currentDoctor.doctorName }} - 选择时段</text>
        <text class="close" @click="closePanel">×</text>
      </view>

      <scroll-view class="schedule-list" scroll-y v-if="schedules.length">
        <view class="schedule-item" v-for="s in schedules" :key="s.id" @click="selectSchedule(s)">
          <view class="s-left">
            <text class="s-date">{{ s.workDate }} {{ s.weekday }}</text>
            <text class="s-period">{{ s.periodName }} · {{ s.deptName }}</text>
          </view>
          <view class="s-right">
            <text class="s-fee">¥{{ s.regFeeYuan }}</text>
            <text class="s-remain">余 {{ s.remainingCount }}</text>
          </view>
        </view>
      </scroll-view>

      <view class="slot-box" v-if="currentSchedule">
        <view class="slot-title">{{ currentSchedule.workDate }} {{ currentSchedule.periodName }} 时段</view>
        <view class="slot-grid">
          <text class="slot" :class="{disabled: !s.available, on: selectedSlotId === s.id}"
                v-for="s in slots" :key="s.id" @click="selectSlot(s)">{{ s.timeRange }}</text>
        </view>
        <view class="slot-empty" v-if="slots.length === 0">该排班暂无时段</view>
      </view>

      <view class="confirm-btn" :class="{disabled: !selectedSlotId}" @click="submitBooking">确认预约</view>
    </view>
  </view>
</template>

<script>
import { listDepartments, listDoctorsByHospital, listHospitals, searchSchedules, scheduleSlots } from '@/api/index.js'
import { createAppointment, listVisitPersons } from '@/api/index.js'

export default {
  data() {
    return {
      hospitalId: null,
      hospitalName: '',
      deptName: '',
      crossMode: false,
      allDoctors: [],
      deptList: [],
      deptId: null,
      keyword: '',
      showSearch: false,
      doctorList: [],
      loading: false,
      panelOpen: false,
      currentDoctor: null,
      schedules: [],
      currentSchedule: null,
      slots: [],
      selectedSlotId: null
    }
  },
  onLoad(options) {
    this.hospitalId = options.hospitalId ? Number(options.hospitalId) : null
    this.hospitalName = options.hospitalName ? decodeURIComponent(options.hospitalName) : ''
    this.deptId = options.deptId ? Number(options.deptId) : null
    if (options.deptName) {
      this.crossMode = true
      this.deptName = decodeURIComponent(options.deptName)
      this.deptId = this.deptName
      this.loadCrossDeptDoctors()
      return
    }
    if (this.hospitalId) {
      this.loadDepartments()
      this.loadDoctors()
    }
  },
  methods: {
    goDetail(doc) {
      uni.navigateTo({ url: '/pages/doctor/detail?id=' + doc.id })
    },
    loadCrossDeptDoctors() {
      const self = this
      self.loading = true
      listHospitals('', 1, 50).then(function (res) {
        const hospitals = (res && res.records) || []
        Promise.all(hospitals.map(function (h) {
          return listDoctorsByHospital(h.id, null, '', 1, 50).then(function (r) {
            return (r && r.records) || []
          }).catch(function () { return [] })
        })).then(function (lists) {
          let all = []
          lists.forEach(function (arr) { all = all.concat(arr) })
          self.allDoctors = all
          const deptSet = {}
          const depts = []
          all.forEach(function (d) {
            if (d.deptName && !deptSet[d.deptName]) {
              deptSet[d.deptName] = true
              depts.push({ id: d.deptName, deptName: d.deptName })
            }
          })
          self.deptList = depts
          self.filterCrossDoctors()
        }).catch(function () {}).finally(function () {
          self.loading = false
        })
      }).catch(function () {
        self.loading = false
      })
    },
    filterCrossDoctors() {
      const name = this.deptId
      const kw = (this.keyword || '').trim()
      this.doctorList = this.allDoctors.filter(function (d) {
        const matchDept = !name || name === '全部' || d.deptName === name
        const matchKw = !kw || (d.doctorName || '').indexOf(kw) > -1 || (d.specialty || '').indexOf(kw) > -1
        return matchDept && matchKw
      })
    },
    loadDepartments() {
      const self = this
      listDepartments(self.hospitalId).then(function(list) {
        const flat = []
        function walk(arr) {
          (arr || []).forEach(function(d) {
            flat.push({ id: d.id, deptName: d.deptName })
            if (d.children && d.children.length) walk(d.children)
          })
        }
        walk(list)
        self.deptList = flat
      }).catch(function() {})
    },
    loadDoctors() {
      const self = this
      if (!self.hospitalId) return
      self.loading = true
      listDoctorsByHospital(self.hospitalId, self.deptId, self.keyword, 1, 50).then(function(res) {
        self.doctorList = (res && res.records) || []
      }).catch(function() {}).finally(function() {
        self.loading = false
      })
    },
    reload() {
      if (this.crossMode) {
        this.filterCrossDoctors()
        return
      }
      this.loadDoctors()
    },
    selectDept(id) {
      this.deptId = id
      if (this.crossMode) {
        this.filterCrossDoctors()
        return
      }
      this.loadDoctors()
    },
    deptNameOf(id) {
      for (let i = 0; i < this.deptList.length; i++) {
        if (this.deptList[i].id === id) return this.deptList[i].deptName
      }
      return ''
    },
    openSchedules(doc) {
      const self = this
      self.currentDoctor = doc
      self.currentSchedule = null
      self.slots = []
      self.selectedSlotId = null
      self.panelOpen = true
      searchSchedules({ doctorId: doc.id, pageNum: 1, pageSize: 20 }).then(function(res) {
        self.schedules = (res && res.records) || []
      }).catch(function() {})
    },
    selectSchedule(s) {
      const self = this
      self.currentSchedule = s
      self.selectedSlotId = null
      scheduleSlots(s.id).then(function(list) {
        self.slots = list || []
      }).catch(function() {})
    },
    selectSlot(s) {
      if (!s.available) return
      this.selectedSlotId = s.id
    },
    closePanel() {
      this.panelOpen = false
    },
    submitBooking() {
      if (!this.selectedSlotId) {
        return uni.showToast({ title: '请选择时段', icon: 'none' })
      }
      const self = this
      listVisitPersons().then(function(persons) {
        if (!persons || persons.length === 0) {
          uni.showToast({ title: '请先在个人中心添加就诊人', icon: 'none' })
          return
        }
        createAppointment(self.selectedSlotId, persons[0].id).then(function(appt) {
          self.panelOpen = false
          uni.showModal({
            title: '预约成功',
            content: '预约单号：' + appt.appointmentNo + '\n就诊序号：' + appt.queueNo + '\n取号密码：' + appt.pickupCode,
            showCancel: false,
            success: function() {
              uni.switchTab({ url: '/pages/record/record' })
            }
          })
        }).catch(function() {})
      }).catch(function() {})
    }
  }
}
</script>

<style scoped lang="scss">
.page{
  background:#f5f5f5;
  min-height:100vh;
  padding-bottom:40rpx;
}
.head{
  display:flex;
  justify-content:space-between;
  align-items:center;
  padding:24rpx 30rpx;
  background:#fff;
  .title{ font-size:32rpx; font-weight:bold; }
  .search{ color:#007aff; font-size:28rpx; }
}
.search-bar{
  display:flex;
  align-items:center;
  padding:0 30rpx 20rpx;
  background:#fff;
  .search-ipt{ flex:1; background:#f5f6f8; border-radius:40rpx; padding:16rpx 30rpx; font-size:28rpx; }
  .search-btn{ color:#007aff; font-size:28rpx; margin-left:20rpx; }
}
.dept-bar{
  white-space:nowrap;
  background:#fff;
  padding:20rpx 30rpx;
  .dept-tag{
    display:inline-block;
    padding:12rpx 26rpx;
    margin-right:16rpx;
    background:#f5f6f8;
    border-radius:30rpx;
    font-size:26rpx;
    color:#333;
    &.on{ background:#e6f2ff; color:#007aff; }
  }
}
.doc-list{
  padding:20rpx;
  .doc-card{
    display:flex;
    align-items:flex-start;
    background:#fff;
    border-radius:16rpx;
    padding:24rpx;
    margin-bottom:20rpx;
    .avatar{ width:100rpx; height:100rpx; border-radius:50%; margin-right:20rpx; flex-shrink:0; }
    .doc-info{
      flex:1;
      .row1{ .d-name{ font-size:32rpx; font-weight:bold; margin-right:12rpx; } .d-title{ font-size:24rpx; color:#666; } }
      .dept{ font-size:24rpx; color:#999; margin:8rpx 0; }
      .good{ font-size:24rpx; color:#666; }
      .fee{ font-size:24rpx; color:#ff7900; margin-top:8rpx; }
    }
    .book-btn{
      background:#007aff;
      color:#fff;
      font-size:26rpx;
      padding:12rpx 28rpx;
      border-radius:30rpx;
      margin-left:16rpx;
      flex-shrink:0;
    }
  }
  .empty{ text-align:center; color:#999; padding:80rpx 0; font-size:28rpx; }
}
.mask{ position:fixed; left:0; top:0; right:0; bottom:0; background:rgba(0,0,0,.4); z-index:10; }
.panel{
  position:fixed;
  left:0; right:0; bottom:0;
  background:#fff;
  border-radius:24rpx 24rpx 0 0;
  padding:30rpx;
  z-index:20;
  max-height:80vh;
  .panel-head{
    display:flex;
    justify-content:space-between;
    align-items:center;
    margin-bottom:20rpx;
    .panel-title{ font-size:30rpx; font-weight:bold; }
    .close{ font-size:40rpx; color:#999; padding:0 10rpx; }
  }
  .schedule-list{
    max-height:300rpx;
    .schedule-item{
      display:flex;
      justify-content:space-between;
      align-items:center;
      padding:20rpx 0;
      border-bottom:1rpx solid #f0f0f0;
      .s-date{ font-size:28rpx; font-weight:500; display:block; }
      .s-period{ font-size:24rpx; color:#999; }
      .s-right{ text-align:right; }
      .s-fee{ color:#ff7900; font-size:28rpx; display:block; }
      .s-remain{ font-size:24rpx; color:#666; }
    }
  }
  .slot-box{
    margin-top:20rpx;
    .slot-title{ font-size:26rpx; color:#666; margin-bottom:16rpx; }
    .slot-grid{
      display:grid;
      grid-template-columns:repeat(3,1fr);
      gap:16rpx;
      .slot{
        text-align:center;
        padding:16rpx 0;
        background:#f5f6f8;
        border-radius:10rpx;
        font-size:26rpx;
        &.on{ background:#e6f2ff; color:#007aff; border:1rpx solid #007aff; }
        &.disabled{ color:#ccc; }
      }
    }
    .slot-empty{ text-align:center; color:#999; font-size:26rpx; padding:30rpx 0; }
  }
  .confirm-btn{
    margin-top:30rpx;
    background:#007aff;
    color:#fff;
    text-align:center;
    padding:24rpx 0;
    border-radius:40rpx;
    font-size:30rpx;
    &.disabled{ opacity:.6; }
  }
}
</style>
