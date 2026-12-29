<template>
  <view class="page">
    <view class="head">
      <view class="name">{{ hospital.name || '医院' }}</view>
      <view class="tags">
        <text class="tag" v-if="hospital.levelName">{{ hospital.levelName }}</text>
        <text class="tag" v-if="hospital.categoryName">{{ hospital.categoryName }}</text>
      </view>
      <view class="addr" v-if="hospital.address">{{ hospital.address }}</view>
      <view class="phone" v-if="hospital.contactPhone">电话：{{ hospital.contactPhone }}</view>
    </view>

    <view class="card">
      <view class="card-title">科室</view>
      <view class="dept-grid">
        <view class="dept" v-for="d in departments" :key="d.id" @click="goDoctors(d)">
          {{ d.deptName }}
        </view>
      </view>
      <view class="tip" v-if="departments.length === 0">暂无科室数据</view>
    </view>

    <view class="card">
      <view class="card-title">
        医生
        <text class="more" @click="goAllDoctors">查看全部 ></text>
      </view>
      <view class="doctor" v-for="doc in doctors" :key="doc.id" @click="goDoctor(doc)">
        <image class="avatar" :src="doc.avatarUrl || '/static/c1.png'" mode="aspectFill"></image>
        <view class="doc-info">
          <view class="doc-name">{{ doc.doctorName }} <text class="doc-title">{{ doc.titleName }}</text></view>
          <view class="doc-specialty" v-if="doc.specialty">擅长：{{ doc.specialty }}</view>
        </view>
      </view>
      <view class="tip" v-if="doctors.length === 0">暂无医生</view>
    </view>

    <view class="card">
      <view class="card-title">
        就诊评价
        <text class="score" v-if="summary && summary.total">评分 {{ summary.averageScore }} · {{ summary.total }} 条</text>
      </view>
      <view class="review" v-for="r in reviews" :key="r.id">
        <view class="r-head">
          <text>{{ r.anonymous ? '匿名用户' : (r.patientName || '用户') }}</text>
          <text class="r-score">{{ r.score }} 分</text>
        </view>
        <view class="r-content">{{ r.content }}</view>
      </view>
      <view class="tip" v-if="reviews.length === 0">暂无评价</view>
    </view>
  </view>
</template>

<script>
import { listHospitals, listDepartments, listDoctorsByHospital, hospitalReviews, reviewSummary } from '@/api/index.js'

export default {
  data() {
    return {
      hospitalId: null,
      hospital: {},
      departments: [],
      doctors: [],
      summary: null,
      reviews: []
    }
  },
  onLoad(options) {
    this.hospitalId = options.id
    this.hospital = uni.getStorageSync('hospital_' + options.id) || {}
    this.load()
  },
  methods: {
    load() {
      const self = this
      if (!self.hospital.name) {
        listHospitals('', 1, 100).then(function(res) {
          const list = (res && res.records) || []
          for (let i = 0; i < list.length; i++) {
            if (String(list[i].id) === String(self.hospitalId)) {
              self.hospital = list[i]
              break
            }
          }
        }).catch(function() {})
      }
      listDepartments(self.hospitalId).then(function(list) {
        const flat = []
        function walk(arr) {
          (arr || []).forEach(function(d) {
            flat.push({ id: d.id, deptName: d.deptName })
            if (d.children && d.children.length) walk(d.children)
          })
        }
        walk(list)
        self.departments = flat
      }).catch(function() {})
      listDoctorsByHospital(self.hospitalId, null, '', 1, 5).then(function(res) {
        self.doctors = (res && res.records) || []
      }).catch(function() {})
      reviewSummary({ hospitalId: self.hospitalId }).then(function(s) {
        self.summary = s
      }).catch(function() {})
      hospitalReviews(self.hospitalId, 1, 3).then(function(res) {
        self.reviews = (res && res.records) || []
      }).catch(function() {})
    },
    goDoctors(d) {
      uni.navigateTo({
        url: '/pages/doctor/doctor?hospitalId=' + this.hospitalId + '&deptId=' + d.id +
          '&hospitalName=' + encodeURIComponent(this.hospital.name || '')
      })
    },
    goAllDoctors() {
      uni.navigateTo({
        url: '/pages/doctor/doctor?hospitalId=' + this.hospitalId +
          '&hospitalName=' + encodeURIComponent(this.hospital.name || '')
      })
    },
    goDoctor(doc) {
      uni.navigateTo({ url: '/pages/doctor/detail?id=' + doc.id })
    }
  }
}
</script>

<style scoped lang="scss">
.page{ background:#f5f6f8; min-height:100vh; padding-bottom:40rpx; }
.head{ background:linear-gradient(#b8e0ff,#e6f2ff); padding:40rpx 30rpx;
  .name{ font-size:40rpx; font-weight:bold; }
  .tags{ margin-top:10rpx; }
  .tag{ display:inline-block; font-size:24rpx; color:#007aff; background:#fff; border-radius:8rpx; padding:4rpx 14rpx; margin-right:10rpx; }
  .addr{ font-size:26rpx; color:#555; margin-top:12rpx; }
  .phone{ font-size:26rpx; color:#555; margin-top:6rpx; }
}
.card{ background:#fff; margin:20rpx; border-radius:16rpx; padding:24rpx;
  .card-title{ font-size:30rpx; font-weight:bold; margin-bottom:16rpx; display:flex; justify-content:space-between; align-items:center;
    .more{ font-size:24rpx; color:#007aff; font-weight:normal; }
    .score{ font-size:24rpx; color:#ff7900; font-weight:normal; }
  }
  .dept-grid{ display:grid; grid-template-columns:repeat(4,1fr); gap:16rpx;
    .dept{ text-align:center; background:#f5f6f8; border-radius:10rpx; padding:18rpx 0; font-size:26rpx; }
  }
  .doctor{ display:flex; align-items:center; padding:16rpx 0; border-bottom:1rpx solid #f2f2f2;
    .avatar{ width:90rpx; height:90rpx; border-radius:50%; margin-right:20rpx; }
    .doc-info{ flex:1;
      .doc-name{ font-size:30rpx; }
      .doc-title{ font-size:24rpx; color:#666; margin-left:8rpx; }
      .doc-specialty{ font-size:24rpx; color:#999; margin-top:6rpx; }
    }
  }
  .review{ padding:14rpx 0; border-bottom:1rpx solid #f2f2f2;
    .r-head{ display:flex; justify-content:space-between; font-size:26rpx; color:#333; }
    .r-score{ color:#ff7900; }
    .r-content{ font-size:26rpx; color:#333; margin-top:6rpx; }
  }
  .tip{ font-size:26rpx; color:#999; }
}
</style>
