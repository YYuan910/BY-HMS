<template>
  <view class="page">
    <view class="head">
      <view class="title">就诊人管理</view>
      <view class="sub">最多可添加 5 位就诊人，预约时可选择</view>
    </view>

    <view class="list">
      <view class="card" v-for="p in persons" :key="p.id">
        <view class="row1">
          <text class="name">{{ p.personName }}</text>
          <text class="default" v-if="p.isDefault === 1">默认</text>
          <text class="relation">{{ p.relation }}</text>
        </view>
        <view class="row2">{{ p.idCardMask }}<text v-if="p.phone">　{{ p.phone }}</text></view>
        <view class="actions">
          <text v-if="p.isDefault !== 1" @click="setDefault(p)">设为默认</text>
          <text @click="openEdit(p)">编辑</text>
          <text class="danger" @click="remove(p)">删除</text>
        </view>
      </view>
      <view class="empty" v-if="persons.length === 0">还没有就诊人</view>
    </view>

    <view class="add-btn" v-if="persons.length < 5" @click="openAdd">+ 添加就诊人</view>

    <view class="mask" v-if="dialogOpen" @click="dialogOpen = false"></view>
    <view class="dialog" v-if="dialogOpen">
      <view class="d-title">{{ editingId ? '编辑就诊人' : '添加就诊人' }}</view>
      <input class="d-ipt" v-model="form.personName" placeholder="就诊人姓名" />
      <input class="d-ipt" v-model="form.idCard" placeholder="18 位身份证号" maxlength="18" />
      <input class="d-ipt" v-model="form.phone" placeholder="联系电话（选填）" maxlength="11" />
      <input class="d-ipt" v-model="form.relation" placeholder="与本人关系，如：父母/配偶/子女" />
      <view class="d-actions">
        <text class="d-cancel" @click="dialogOpen = false">取消</text>
        <text class="d-ok" @click="submit">保存</text>
      </view>
    </view>
  </view>
</template>

<script>
import { getProfile, addVisitPerson, updateVisitPerson, deleteVisitPerson, setDefaultVisitPerson } from '@/api/index.js'

export default {
  data() {
    return {
      persons: [],
      dialogOpen: false,
      editingId: null,
      form: { personName: '', idCard: '', phone: '', relation: '' }
    }
  },
  onShow() {
    this.load()
  },
  methods: {
    load() {
      const self = this
      getProfile().then(function(p) {
        self.persons = (p && p.visitPersons) || []
      }).catch(function() {})
    },
    openAdd() {
      this.editingId = null
      this.form = { personName: '', idCard: '', phone: '', relation: '' }
      this.dialogOpen = true
    },
    openEdit(p) {
      this.editingId = p.id
      this.form = { personName: p.personName, idCard: '', phone: p.phone || '', relation: p.relation || '' }
      this.dialogOpen = true
    },
    submit() {
      const f = this.form
      if (!f.personName) return uni.showToast({ title: '请输入姓名', icon: 'none' })
      if (!/^\d{17}[\dXx]$/.test(f.idCard)) return uni.showToast({ title: '请输入完整身份证号', icon: 'none' })
      if (!f.relation) return uni.showToast({ title: '请填写与本人关系', icon: 'none' })
      const self = this
      const task = self.editingId ? updateVisitPerson(self.editingId, f) : addVisitPerson(f)
      task.then(function() {
        self.dialogOpen = false
        uni.showToast({ title: '保存成功', icon: 'success' })
        self.load()
      }).catch(function() {})
    },
    setDefault(p) {
      const self = this
      setDefaultVisitPerson(p.id).then(function() {
        uni.showToast({ title: '已设为默认', icon: 'success' })
        self.load()
      }).catch(function() {})
    },
    remove(p) {
      const self = this
      uni.showModal({
        title: '删除就诊人',
        content: '确定删除「' + p.personName + '」吗？',
        success: function(res) {
          if (!res.confirm) return
          deleteVisitPerson(p.id).then(function() {
            uni.showToast({ title: '已删除', icon: 'success' })
            self.load()
          }).catch(function() {})
        }
      })
    }
  }
}
</script>

<style scoped lang="scss">
.page{ background:#f5f6f8; min-height:100vh; padding-bottom:160rpx; }
.head{ background:#fff; padding:30rpx;
  .title{ font-size:34rpx; font-weight:bold; }
  .sub{ font-size:24rpx; color:#999; margin-top:8rpx; }
}
.list{
  padding:20rpx;
  .card{ background:#fff; border-radius:16rpx; padding:24rpx; margin-bottom:16rpx;
    .row1{ display:flex; align-items:center;
      .name{ font-size:30rpx; font-weight:bold; }
      .default{ font-size:22rpx; color:#fff; background:#007aff; border-radius:8rpx; padding:2rpx 10rpx; margin-left:10rpx; }
      .relation{ font-size:24rpx; color:#999; margin-left:auto; }
    }
    .row2{ font-size:24rpx; color:#999; margin-top:10rpx; }
    .actions{ display:flex; justify-content:flex-end; margin-top:16rpx;
      text{ font-size:26rpx; color:#007aff; margin-left:28rpx; }
      .danger{ color:#ff4d4f; }
    }
  }
  .empty{ text-align:center; color:#999; padding:100rpx 0; font-size:28rpx; }
}
.add-btn{ position:fixed; left:40rpx; right:40rpx; bottom:40rpx; background:#007aff; color:#fff; text-align:center; padding:24rpx 0; border-radius:44rpx; font-size:30rpx; }
.mask{ position:fixed; left:0; top:0; right:0; bottom:0; background:rgba(0,0,0,.4); z-index:10; }
.dialog{
  position:fixed; left:50rpx; right:50rpx; top:26vh; background:#fff; border-radius:20rpx; padding:30rpx; z-index:20;
  .d-title{ font-size:32rpx; font-weight:bold; text-align:center; margin-bottom:24rpx; }
  .d-ipt{ background:#f5f6f8; border-radius:12rpx; padding:18rpx 24rpx; font-size:28rpx; margin-bottom:16rpx; }
  .d-actions{ display:flex; justify-content:space-between; margin-top:20rpx;
    .d-cancel{ color:#999; padding:16rpx 40rpx; }
    .d-ok{ color:#fff; background:#007aff; padding:16rpx 50rpx; border-radius:40rpx; }
  }
}
</style>
