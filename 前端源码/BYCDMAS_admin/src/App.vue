<template>
  <router-view />
</template>

<style>
/* ===== 全局绿色主题 ===== */
:root {
  --el-color-primary: #22c55e;
  --el-color-primary-light-3: #5fd68b;
  --el-color-primary-light-5: #8ce3ab;
  --el-color-primary-light-7: #bdf0cc;
  --el-color-primary-light-8: #d7f5e0;
  --el-color-primary-light-9: #ebfaf0;
  --el-color-primary-dark-2: #1a9e4b;
  --el-border-radius-base: 8px;
}

body {
  background: #f5f7f9;
  font-family: 'Microsoft YaHei', 'PingFang SC', sans-serif;
}

/* 卡片：圆角 + 柔和阴影 */
.el-card {
  border-radius: 12px !important;
  border: none !important;
  box-shadow: 0 1px 6px rgba(15, 40, 30, .06) !important;
}

/* 表格：圆角、表头浅色、hover 行变色 */
.el-table { border-radius: 8px; --el-table-header-bg-color: #f0f5f2; }
.el-table th.el-table__cell { font-weight: bold; color: #374151; }
.el-table tbody tr:hover > td { background: #ebfaf0 !important; }

/* 按钮：圆角 + hover 微浮起 */
.el-button { border-radius: 8px; transition: all .2s; }
.el-button--primary:hover { box-shadow: 0 4px 12px rgba(34, 197, 94, .3); }

/* 弹窗圆角 */
.el-dialog { border-radius: 14px; }
.el-dialog__header { border-bottom: 1px solid #f0f0f0; padding-bottom: 12px; }

/* 输入框、下拉框圆角 */
.el-input__wrapper, .el-select__wrapper { border-radius: 8px; }

/* 分页居中右对齐 */
.el-pagination { justify-content: flex-end; margin-top: 14px; }

/* 标签圆角 */
.el-tag { border-radius: 6px; }

/* 侧边栏菜单字距 */
.el-menu-item { letter-spacing: 1px; }

/* 滚动条美化 */
::-webkit-scrollbar { width: 8px; height: 8px; }
::-webkit-scrollbar-thumb { background: #c9d6cf; border-radius: 4px; }
::-webkit-scrollbar-track { background: transparent; }

/* ===== 第二层：动效与细节 ===== */

/* 侧边栏：选中项左侧绿色指示条 + 半透明底 */
.el-menu-item.is-active {
  background: rgba(34, 197, 94, .12) !important;
  border-left: 3px solid #22c55e;
  padding-left: 37px !important;
  font-weight: bold;
}

/* 顶栏吸顶加阴影，滚动时更明显 */
.el-header {
  position: sticky;
  top: 0;
  z-index: 10;
}

/* 统计卡：hover 浮起 + 数字变色 */
.el-card { transition: transform .2s, box-shadow .2s; }
.el-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 8px 20px rgba(34, 197, 94, .12) !important;
}
.stat-num { font-family: 'Segoe UI', sans-serif; letter-spacing: 1px; }

/* 表头字色加深 + 去掉表格底部多余横线 */
.el-table th.el-table__cell { background: #f0f5f2 !important; }
.el-table::before { display: none; }

/* 斑马纹换成淡绿 */
.el-table--striped .el-table__body tr.el-table__row--striped td {
  background: #fafdfb !important;
}

/* 标签更圆润、小号 */
.el-tag { border-radius: 20px; padding: 0 10px; }

/* 弹窗标题带绿色小竖条 */
.el-dialog__title {
  position: relative;
  padding-left: 12px;
  font-weight: bold;
}
.el-dialog__title::before {
  content: '';
  position: absolute;
  left: 0; top: 2px; bottom: 2px;
  width: 4px;
  border-radius: 2px;
  background: #22c55e;
}

/* 页面内容进场动画（每次切换页面淡入） */
.el-main > div, .el-main > .el-card {
  animation: fadeUp .25s ease;
}
@keyframes fadeUp {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}

/* 按钮点击时的涟漪感 */
.el-button:active { transform: scale(.96); }

</style>
