<template>
  <view class="page">
    <!-- 顶部搜索 -->
    <uni-search-bar placeholder="搜索医院、科室、医生" @click="goSearch" readonly />
    <!-- banner -->
    <view class="banner">
		<image class="banner-bg" src="/image/u24.jpg" mode="aspectFill"></image>
      
    </view>
    <!-- 功能入口 -->
    <view class="func-row">
      <view class="func-item" @click="goGuahao">
        <view class="func-icon">📅</view>
        <view class="func-name">预约挂号</view>
      </view>
      <view class="func-item" @click="goPatient">
        <view class="func-icon">👤</view>
        <view class="func-name">就诊人</view>
      </view>
      <view class="func-item" @click="goFile">
        <view class="func-icon">📩</view>
        <view class="func-name">健康档案</view>
      </view>
    </view>
    <!-- 推荐医院 -->
    <view class="section">
      <view class="section-head">
        <text class="section-title">推荐医院</text>
        <text class="more" @click="goAllHospital">更多 ></text>
      </view>
      <view class="hospital-grid">
        <view class="hospital-card" v-for="item in hospitalList" :key="item.id" @click="goDoctorList(item)">
          <view class="h-name">{{ item.name }}</view>
          <view class="h-level">{{ item.level }}</view>
          <view class="h-addr">{{ item.address }}</view>
        </view>
      </view>
    </view>
    <!-- 热门科室 -->
    <view class="section">
      <view class="section-head">
        <text class="section-title">热门科室</text>
        <text class="more" @click="goAllDept">全部科室 ></text>
      </view>
      <view class="dept-grid">
        <view class="dept-item" v-for="item in deptList" :key="item.id" @click="goDoctorList(item)">
          <view class="dept-icon">
            <image :src="item.icon" mode="aspectFit"></image>
          </view>
          <view class="dept-name">{{ item.name }}</view>
        </view>
      </view>

    </view>
  </view>
  





</template>
<script>
import { listHospitals, listDepartments } from '@/api/index.js'

const DEPT_ICONS = {
  '皮肤科': '/static/dept/skin.svg',  '中医科': '/static/dept/tcm.svg',
  '耳鼻喉科': '/static/dept/ent.svg',
  '妇科': '/static/dept/gynecology.svg',
  '骨科': '/static/dept/orthopedics.svg',
  '神经内科': '/static/dept/neuro.svg',
  '精神心理': '/static/dept/psychology.svg',
  '肿瘤科': '/static/dept/oncology.svg',
  '肛肠科': '/static/dept/anorectal.svg',
  '消化内科': '/static/dept/digestive.svg'
}

export default {
  data: function () {
    return {
      hospitalList: [],
      deptList: [],
      firstHospitalId: null,
      loading: false
    }
  },
  onShow: function () {
    if (!this.loading && this.hospitalList.length === 0) {
      this.loadData()
    }
  },
  methods: {
    loadData: function () {
      var self = this
      // 5 分钟内的缓存直接渲染，避免每次切 tab 都等接口
      var cache = uni.getStorageSync('home_cache_v3')
      if (cache && cache.time && (Date.now() - cache.time < 5 * 60 * 1000)) {
        self.hospitalList = cache.hospitals || []
        self.deptList = cache.depts || []
        self.firstHospitalId = cache.firstHospitalId || null
        return
      }
      self.loading = true
      listHospitals('', 1, 50).then(function (res) {
        var records = (res && res.records) || []
        self.hospitalList = records.slice(0, 4).map(function (h) {
          return {
            id: h.id,
            name: h.name,
            level: h.levelName || '',
            address: h.address || ''
          }
        })
        if (records.length) {
          self.loadFirstDepartments(records)
        }
      }).catch(function () {}).finally(function () {
        self.loading = false
      })
    },
    loadDepartments: function (hospitalId) {
      var self = this
      listDepartments(hospitalId).then(function (list) {
        var flat = []
        function walk(arr) {
          (arr || []).forEach(function (d) {
            flat.push({ id: d.id, name: d.deptName, hospitalId: d.hospitalId })
            if (d.children && d.children.length) walk(d.children)
          })
        }
        walk(list)
        self.deptList = flat.slice(0, 10).map(function (d) {
          return {
            id: d.id,
            name: d.name,
            hospitalId: d.hospitalId,
            icon: DEPT_ICONS[d.name] || '/static/dept/skin.svg'
          }
        })
      }).catch(function () {})
    },
    /**
     * 依次尝试医院，直到找到有科室的那家，避免首页"热门科室"空着
     */
    loadFirstDepartments: function (hospitals) {
      var self = this
      if (!hospitals || !hospitals.length) {
        self.deptList = []
        self.saveHomeCache()
        return
      }
      // 科室互通：合并所有展示医院的科室，按名称去重
      var tasks = hospitals.slice(0, 30).map(function (h) {
        return listDepartments(h.id).then(function (list) {
          var flat = []
          function walk(arr) {
            (arr || []).forEach(function (d) {
              flat.push({ id: d.id, name: d.deptName, hospitalId: d.hospitalId })
              if (d.children && d.children.length) walk(d.children)
            })
          }
          walk(list)
          return { hospitalId: h.id, list: flat }
        }).catch(function () {
          return { hospitalId: h.id, list: [] }
        })
      })
      Promise.all(tasks).then(function (results) {
        var merged = []
        var seen = {}
        var firstHospital = null
        results.forEach(function (r) {
          if (!firstHospital && r.list.length) firstHospital = r.hospitalId
          r.list.forEach(function (d) {
            var key = d.name
            if (!seen[key]) {
              seen[key] = true
              merged.push(d)
            }
          })
        })
        self.firstHospitalId = firstHospital
        self.deptList = merged.slice(0, 10).map(function (d) {
          return {
            id: d.id,
            name: d.name,
            hospitalId: d.hospitalId,
            icon: DEPT_ICONS[d.name] || '/static/dept/skin.svg'
          }
        })
        self.saveHomeCache()
      }).catch(function () {
        self.deptList = []
      })
    },
    saveHomeCache: function () {
      uni.setStorageSync('home_cache_v3', {
        time: Date.now(),
        hospitals: this.hospitalList,
        depts: this.deptList,
        firstHospitalId: this.firstHospitalId
      })
    },
    goSearch: function () {
      uni.navigateTo({ url: "/pages/hospital/hospital" })
    },
    goGuahao: function () {
      uni.navigateTo({ url: "/pages/hospital/hospital" })
    },
    goPatient: function () {
      uni.switchTab({ url: "/pages/user/user" })
    },
    goFile: function () {
      uni.switchTab({ url: "/pages/record/record" })
    },
    goAllHospital: function () {
      uni.navigateTo({ url: "/pages/hospital/hospital" })
    },
    goAllDept: function () {
      var id = this.firstHospitalId
      uni.navigateTo({ url: "/pages/doctor/doctor" + (id ? "?hospitalId=" + id : "") })
    },
    goDoctorList: function (item) {
      if (item.name) {
        // 科室互通：按科室名称跨医院查询医生
        uni.navigateTo({ url: "/pages/doctor/doctor?deptName=" + encodeURIComponent(item.name) })
      } else {
        uni.setStorageSync('hospital_' + item.hospitalId, item)
        uni.navigateTo({ url: "/pages/hospital/detail?id=" + item.hospitalId })
      }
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
.banner{
	image{
		width:100%;
		height: 300rpx;
	} 
}
.func-row{
  display:flex;
  justify-content: space-around;
  padding:20rpx;
  .func-item{
    display:flex;
    flex-direction:column;
    align-items:center;
    .func-icon{
      width:100rpx;
      height:100rpx;
      background:#fff;
      border-radius:20rpx;
      display:flex;
      align-items:center;
      justify-content:center;
      font-size:44rpx;
    }
    .func-name{
      margin-top:10rpx;
      font-size:26rpx;
    }
  }
}
.dept-wrap {
  display: flex;
  flex-wrap: wrap;
  padding: 20rpx;
  .dept-item {
    width: 20%;
    display: flex;
    flex-direction: column;
    align-items: center;
    margin-bottom: 24rpx;
    .icon-circle {
      width: 100rpx;
      height: 100rpx;
      background-color: #e8f4ff;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      image {
        width: 60rpx;
        height: 60rpx;
      }
    }
    .dept-name {
      margin-top: 12rpx;
      font-size: 26rpx;
      color: #333;
    }
  }
}

.section{
  margin:20rpx;
  .section-head{
    display:flex;
    justify-content:space-between;
    align-items:center;
    margin-bottom:20rpx;
    .section-title{
      font-size:32rpx;
      font-weight:bold;
    }
    .more{
      color:#007aff;
      font-size:26rpx;
    }
  }
}
.hospital-grid{
  display:grid;
  grid-template-columns: 1fr 1fr;
  gap:20rpx;
  .hospital-card{
    background:#fff;
    border-radius:20rpx;
    padding:24rpx;
    .h-name{
      font-size:30rpx;
      font-weight:500;
    }
    .h-level{
      color:#666;
      font-size:24rpx;
      margin:8rpx 0;
    }
    .h-addr{
      color:#999;
      font-size:22rpx;
    }
  }
}
.dept-grid{
  display:grid;
  grid-template-columns: repeat(5,1fr);
  gap:20rpx;
  .dept-item{
    display:flex;
    flex-direction:column;
    align-items:center;
    .dept-icon{
      width:80rpx;
      height:80rpx;
      background:#e6f4ff;
      border-radius:50%;
      display:flex;
      align-items:center;
      justify-content:center;
      font-size:36rpx;
    }
    .dept-name{
      margin-top:8rpx;
      font-size:24rpx;
    }
  }
}
</style>
