/*
 * Để trang Quản lý tự cập nhật, dùng lại kết nối của notifications.js.
 *
 * Chỉ nghe một chỗ rồi chia tin cho trang đang mở, vì notifications.js không có hàm gỡ,
 * trang nào cũng tự nghe thì chuyển qua lại vài lần là bị gọi chồng.
 *
 * Trang đăng ký bằng OB.managerRealtime.on('payouts', tai_lai), chuyển mục thì tự gỡ. Tin tới dồn dập thì gom 1 giây.
 * Các phần: overview, moderation, payouts, refunds, transactions, commissions.
 */
(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || OB.managerRealtime) { return; }

  var DEBOUNCE_MS = 1000;
  var ALL = ['overview', 'moderation', 'payouts', 'refunds', 'transactions', 'commissions'];

  // loại thông báo -> phần cần tải lại
  var BY_NOTIFICATION = {
    GIAN_HANG_CHO_DUYET: ['moderation', 'overview'],
    SACH_CHO_DUYET: ['moderation', 'overview'],
    THAY_DOI_CUA_HANG_CHO_DUYET: ['moderation', 'overview'],
    TUA_SACH_CHO_DUYET: ['moderation', 'overview'],
    BAI_DANG_CHO_DUYET: ['moderation', 'overview'],
    KHIEU_NAI_TRA_HANG: ['moderation', 'overview'],
    CAN_HOAN_TIEN: ['refunds', 'overview'],
    CAN_CHI_CUA_HANG: ['payouts', 'overview'],
    GIAO_DICH_LECH: ['transactions', 'overview']
  };

  var handlers = {};
  var pending = {};
  var timer = null;

  function push(phans) {
    phans.forEach(function (phan) { pending[phan] = true; });
    if (!timer) { timer = window.setTimeout(flush, DEBOUNCE_MS); }
  }

  function run(phan) {
    (handlers[phan] || []).slice().forEach(function (fn) {
      try { fn(); } catch (e) { }
    });
  }

  function flush() {
    timer = null;
    var phans = Object.keys(pending);
    pending = {};
    if (!phans.length) { return; }
    refreshBadges();
    phans.forEach(run);
  }

  // Số việc chờ trên sidebar
  function refreshBadges() {
    if (!OB.auth.isLoggedIn()) { return Promise.resolve(); }
    return OB.request('GET', '/api/management/overview/badges').then(function (data) {
      var so = data || {};
      setBadge('moderation', so.kiemDuyet);
      setBadge('payments', so.thanhToan);
      setBadge('mod-stores', so.cuaHang);
      setBadge('mod-books', so.sach);
      setBadge('mod-changes', so.doiThongTin);
      setBadge('mod-titles', so.tuaSach);
      setBadge('mod-posts', (so.video || 0) + (so.latThu || 0));
      setBadge('mod-videos', so.video);
      setBadge('mod-peeks', so.latThu);
      setBadge('mod-returns', so.khieuNai);
    }, function () { });
  }

  function setBadge(name, count) {
    var nodes = document.querySelectorAll('[data-badge="' + name + '"]');
    for (var i = 0; i < nodes.length; i++) {
      var n = Number(count) || 0;
      nodes[i].textContent = n > 99 ? '99+' : String(n);
      nodes[i].classList.toggle('d-none', n === 0);
    }
  }

  function onMessage(tin) {
    if (!tin) { return; }
    if (tin.resync) { push(ALL); return; }
    if (tin.type === 'DU_LIEU_THAY_DOI') {
      var phans = BY_NOTIFICATION[tin.loai];
      if (phans) { push(phans); }
      return;
    }
    if (tin.type === 'VAN_HANH_THAY_DOI' && tin.phan) {
      push([tin.phan, 'overview']);
    }
  }

  var api = {
    // Chuyển mục thì tự gỡ
    on: function (phan, fn) {
      (handlers[phan] = handlers[phan] || []).push(fn);
    },
    // Nút làm mới: tải lại hết
    refreshAll: function () {
      refreshBadges();
      Object.keys(handlers).forEach(run);
    },
    refreshBadges: refreshBadges
  };
  OB.managerRealtime = api;

  document.addEventListener('manager:leave', function () {
    handlers = {};
    pending = {};
    if (timer) { window.clearTimeout(timer); timer = null; }
  });

  if (OB.notifications) {
    OB.notifications.onChange(onMessage);
    refreshBadges();
  }
})();
