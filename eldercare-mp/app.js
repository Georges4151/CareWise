App({
  globalData: {
    userInfo: null
  },

  onLaunch() {
    const cached = wx.getStorageSync('ec_user')
    if (cached) {
      this.globalData.userInfo = cached
    }
  }
})
