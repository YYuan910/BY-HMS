<template>
  <view class="page">
    <view class="search-bar">
      <input class="search-ipt" v-model="keyword" placeholder="搜索医院名称" confirm-type="search" @confirm="reload" />
      <text class="search-btn" @click="reload">搜索</text>
    </view>

    <view class="hosp-list">
      <view class="hosp-card" v-for="h in hospitalList" :key="h.id" @click="goDoctors(h)">
        <view class="hosp-head">
          <view class="hosp-info">
            <view class="h-name">{{ h.name }}</view>
            <view class="h-tags">
              <text class="lv" v-if="h.levelName">{{ h.levelName }}</text>
              <text class="cat" v-if="h.categoryName">| {{ h.categoryName }}</text>
            </view>
            <view class="h-addr" v-if="h.address">{{ h.address }}</view>
            <view class="h-phone" v-if="h.contactPhone">电话：{{ h.contactPhone }}</view>
          </view>
        </view>
      </view>
      <view class="empty" v-if="!loading && hospitalList.length === 0">暂无医院数据</view>
      <view class="empty" v-if="loading">加载中...</view>
    </view>
  </view>
</template>

<script>
import { listHospitals } from '@/api/index.js'

export default {
  data() {
    return {
      keyword: '',
      hospitalList: [],
      pageNum: 1,
      pageSize: 20,
      total: 0,
      loading: false
    }
  },
  onLoad() {
    this.reload()
  },
  methods: {
    reload() {
      this.pageNum = 1
      this.load()
    },
    load() {
      const self = this
      self.loading = true
      listHospitals(self.keyword, self.pageNum, self.pageSize).then(function(res) {
        self.hospitalList = (res && res.records) || []
        self.total = (res && res.total) || 0
      }).catch(function() {}).finally(function() {
        self.loading = false
      })
    },
    goDoctors(h) {
      uni.setStorageSync('hospital_' + h.id, h)
      uni.navigateTo({ url: '/pages/hospital/detail?id=' + h.id })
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
.search-bar{
  display:flex;
  align-items:center;
  padding:20rpx;
  background:#fff;
  .search-ipt{
    flex:1;
    background:#f5f6f8;
    border-radius:40rpx;
    padding:18rpx 30rpx;
    font-size:28rpx;
  }
  .search-btn{
    color:#007aff;
    font-size:30rpx;
    margin-left:20rpx;
  }
}
.hosp-list{
  padding:20rpx;
  .hosp-card{
    background:#fff;
    border-radius:16rpx;
    padding:30rpx;
    margin-bottom:20rpx;
    .h-name{ font-size:32rpx; font-weight:bold; }
    .h-tags{
      margin:10rpx 0;
      font-size:24rpx;
      color:#666;
      .lv{ color:#007aff; }
    }
    .h-addr{ font-size:24rpx; color:#999; }
    .h-phone{ font-size:24rpx; color:#999; margin-top:6rpx; }
  }
  .empty{ text-align:center; color:#999; padding:80rpx 0; font-size:28rpx; }
}
</style>
