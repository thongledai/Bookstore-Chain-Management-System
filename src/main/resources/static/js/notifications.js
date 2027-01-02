/*
 * Chuông thông báo.
 *
 * Danh sách và số chưa đọc lấy từ /api/notifications. WebSocket chỉ báo là có gì mới, trang tự gọi API lấy.
 * Đơn hàng đổi thì nghe onOrderChange, mấy chuyện khác thì onChange hoặc refreshOn.
 * Không mở được socket cũng không sao, tải lại trang là đúng.
 *
 * Trang nào có [data-notify] thì có chuông. Trang admin có chuông riêng nên dùng onNew(...).
 */
(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || OB.notifications) { return; }

  var Auth = OB.auth;
  var API = '/api/notifications';
  var PAGE_SIZE = 10;
  var KEEP_ALIVE_MS = 120000;
  var MAX_RECONNECTS = 3;

  // Có cả biểu tượng, đừng chỉ dựa vào màu
  var LEVELS = {
    NGHIEM_TRONG: { css: 'is-critical', icon: 'bi-shield-exclamation', label: 'Nghiêm trọng' },
    QUAN_TRONG: { css: 'is-important', icon: 'bi-exclamation-circle', label: 'Quan trọng' },
    THONG_TIN: { css: '', icon: 'bi-info-circle', label: '' }
  };

  var unread = 0;
  var newListeners = [];
  var unreadListeners = [];
  var orderListeners = [];
  var changeListeners = [];

  function setUnread(count) {
    unread = Math.max(0, Number(count) || 0);
    unreadListeners.forEach(function (listener) { listener(unread); });
  }

  // Chỉ nhận link trong trang mình, mấy cái kiểu "//evil.example" thì bỏ
  function internalPath(path) {
    var internal = typeof path === 'string'
      && path.charAt(0) === '/'
      && path.charAt(1) !== '/'
      && path.charAt(1) !== '\\';
    return internal ? path : '';
  }

  var Notifications = {

    getUnread: function () { return unread; },

    refreshUnread: function () {
      return OB.request('GET', API + '/unread').then(function (data) {
        setUnread(data && data.soLuong);
      }, function () { });
    },

    list: function (page) {
      return OB.request('GET', API + '?page=' + (page || 0) + '&size=' + PAGE_SIZE);
    },

    markRead: function (maThongBao) {
      return OB.request('PUT', API + '/' + encodeURIComponent(maThongBao) + '/read').then(function () {
        setUnread(unread - 1);
      });
    },

    markAllRead: function () {
      return OB.request('PUT', API + '/read-all').then(function () { setUnread(0); });
    },

    // listener(thongBao): có thông báo mới
    onNew: function (listener) { newListeners.push(listener); },

    // listener(soChuaDoc): số chưa đọc đổi
    onUnreadChange: function (listener) { unreadListeners.push(listener); },

    // listener({ maDH, maDHCH }): có đơn vừa đổi.
    // listener({ resync: true }): vừa nối lại, có thể đã lỡ tin nên tải lại.
    onOrderChange: function (listener) { orderListeners.push(listener); },

    // listener(tin): mọi tin khác, ví dụ
    // { type: 'DU_LIEU_THAY_DOI', loai } hay { type: 'PHIEN_THANH_TOAN_DOI', maPhien, trangThai }.
    // listener({ resync: true }): vừa nối lại, có thể đã lỡ tin nên tải lại.
    onChange: function (listener) { changeListeners.push(listener); },

    // Có thông báo thuộc loais thì tự gọi refresh().
    // Tin dồn dập thì gom lại, tab đang ẩn thì để lúc quay lại mới tải.
    // canRefresh trả false là trang đang bận, lát nữa thử lại.
    refreshOn: function (loais, refresh, canRefresh) {
      var DEBOUNCE_MS = 300;
      var RETRY_MS = 1000;
      var timer = null;
      var stale = false;

      function run() {
        timer = null;
        if (document.hidden) { stale = true; return; }
        if (canRefresh && !canRefresh()) { timer = window.setTimeout(run, RETRY_MS); return; }
        stale = false;
        refresh();
      }

      function schedule() {
        if (!timer) { timer = window.setTimeout(run, DEBOUNCE_MS); }
      }

      changeListeners.push(function (tin) {
        if (tin.resync || (tin.type === 'DU_LIEU_THAY_DOI' && loais.indexOf(tin.loai) >= 0)) { schedule(); }
      });
      document.addEventListener('visibilitychange', function () {
        if (!document.hidden && stale) { schedule(); }
      });
    },

    internalPath: internalPath
  };

  OB.notifications = Notifications;

  // Kết nối

  var socket = null;
  var keepAlive = null;
  var reconnects = 0;
  var leaving = false;
  var dropped = false;

  function notifyOrderChange(info) {
    orderListeners.forEach(function (listener) {
      // Một chỗ lỗi thì mấy chỗ khác vẫn nhận được tin
      try { listener(info); } catch (e) { }
    });
  }

  function notifyChange(tin) {
    changeListeners.forEach(function (listener) {
      // Một chỗ lỗi thì mấy chỗ khác vẫn nhận được tin
      try { listener(tin); } catch (e) { }
    });
  }

  function handleMessage(event) {
    var message;
    try { message = JSON.parse(event.data); } catch (e) { return; }
    if (!message) { return; }

    if (message.type === 'DON_HANG_THAY_DOI') {
      notifyOrderChange({ maDH: message.maDH, maDHCH: message.maDHCH });
      return;
    }

    if (message.type !== 'THONG_BAO_MOI') {
      notifyChange(message);
      return;
    }

    setUnread(message.chuaDoc === undefined || message.chuaDoc === null ? unread + 1 : message.chuaDoc);
    newListeners.forEach(function (listener) { listener(message.thongBao || {}); });
  }

  function closeSocket() {
    if (keepAlive) { window.clearInterval(keepAlive); keepAlive = null; }
    if (socket) {
      socket.onclose = null;
      try { socket.close(); } catch (e) { }
      socket = null;
    }
  }

  // Không để JWT trên URL được nên phải xin vé trước
  function connect() {
    if (socket || leaving || !window.WebSocket || !Auth.isLoggedIn()) { return; }

    OB.request('POST', API + '/ticket').then(function (data) {
      if (!data || !data.ticket || socket || leaving) { return; }

      // http thành ws, https thành wss
      socket = new window.WebSocket(
        window.location.origin.replace(/^http/, 'ws') + '/ws/notifications?ticket=' + encodeURIComponent(data.ticket));

      socket.onopen = function () {
        reconnects = 0;
        // Vừa nối lại thì bảo trang tải lại, lúc mất mạng có thể đã lỡ tin
        if (dropped) { dropped = false; notifyOrderChange({ resync: true }); notifyChange({ resync: true }); }
        // Gửi đều đều để proxy khỏi cắt kết nối
        keepAlive = window.setInterval(function () {
          if (socket && socket.readyState === 1) { socket.send('ping'); }
        }, KEEP_ALIVE_MS);
      };
      socket.onmessage = handleMessage;
      socket.onclose = function () {
        dropped = !leaving;
        closeSocket();
        // Thử vài lần không được thì thôi, tải lại trang chuông vẫn đúng
        if (!leaving && reconnects < MAX_RECONNECTS && Auth.isLoggedIn()) {
          reconnects++;
          window.setTimeout(connect, 5000 * reconnects);
        }
      };
    }, function () { });
  }

  window.addEventListener('pagehide', function () {
    leaving = true;
    closeSocket();
  });

  // Trang tải xong là tự gọi, để public phòng khi cần mở lại
  Notifications.connect = connect;

  // Giao diện chuông

  // Hiện giờ như server ghi, không đổi sang "5 phút trước"
  // vì server trả giờ không kèm múi giờ, đem so với máy khách dễ bị lệch
  function timeLabel(value) {
    var date = new Date(value);
    if (isNaN(date.getTime())) { return ''; }
    return date.toLocaleString('vi-VN', { hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit', year: 'numeric' });
  }

  function el(tag, className, text) {
    var node = document.createElement(tag);
    if (className) { node.className = className; }
    if (text !== undefined) { node.textContent = text; }
    return node;
  }

  function initBell(root) {
    var bell = root.querySelector('[data-notify-bell]');
    var badge = root.querySelector('[data-notify-badge]');
    var listBox = root.querySelector('[data-notify-list]');
    var readAll = root.querySelector('[data-notify-read-all]');
    var more = root.querySelector('[data-notify-more]');
    var nextPage = 0;
    var loading = false;

    function note(message) {
      return el('p', 'notify-note', message);
    }

    // Có tên người dùng, tên cửa hàng bên trong nên phải dùng textContent
    function itemNode(item) {
      var level = LEVELS[item.mucDo] || LEVELS.THONG_TIN;
      var node = el('button', 'notify-item ' + level.css + (item.daDoc ? '' : ' is-unread'));
      node.type = 'button';

      var icon = el('i', 'notify-item-icon bi ' + level.icon);
      icon.setAttribute('aria-hidden', 'true');

      var main = el('span', 'notify-item-main');
      main.appendChild(el('span', 'notify-item-title', item.tieuDe || 'Thông báo'));
      if (item.noiDung) { main.appendChild(el('span', 'notify-item-body', item.noiDung)); }

      var meta = el('span', 'notify-item-meta');
      if (level.label) { meta.appendChild(el('span', '', level.label)); }
      meta.appendChild(el('span', '', timeLabel(item.ngayTao)));
      if (!item.daDoc) {
        var unreadMark = el('span', 'notify-item-unread', 'Chưa đọc');
        unreadMark.setAttribute('data-notify-unread', '');
        meta.appendChild(unreadMark);
      }
      main.appendChild(meta);

      node.appendChild(icon);
      node.appendChild(main);
      node.addEventListener('click', function () { openItem(item, node); });
      return node;
    }

    // Bấm vào thì đánh dấu đã đọc rồi mở trang
    function openItem(item, node) {
      var target = internalPath(item.duongDan);
      var go = function () { if (target) { Auth.navigate(target); } };

      if (item.daDoc) { go(); return; }

      Notifications.markRead(item.maThongBao).then(function () {
        item.daDoc = true;
        node.classList.remove('is-unread');
        var mark = node.querySelector('[data-notify-unread]');
        if (mark) { mark.parentNode.removeChild(mark); }
      }, function () { }).then(go);
    }

    // reset = true là tải lại từ đầu, false là nối thêm
    function load(reset) {
      if (loading) { return; }
      loading = true;

      var page = reset ? 0 : nextPage;
      if (reset) {
        listBox.textContent = '';
        listBox.appendChild(note('Đang tải thông báo...'));
      }

      Notifications.list(page).then(function (data) {
        var items = (data && data.content) || [];
        if (reset) { listBox.textContent = ''; }
        if (reset && !items.length) { listBox.appendChild(note('Bạn chưa có thông báo nào.')); }
        items.forEach(function (item) { listBox.appendChild(itemNode(item)); });

        nextPage = page + 1;
        more.classList.toggle('d-none', !data || nextPage >= data.totalPages);
      }).catch(function (err) {
        if (Auth.handleAuthError(err)) { return; }
        if (reset) {
          listBox.textContent = '';
          listBox.appendChild(note('Không tải được thông báo. Hãy mở lại chuông để thử lại.'));
        }
      }).then(function () { loading = false; });
    }

    Notifications.onUnreadChange(function (count) {
      badge.textContent = count > 99 ? '99+' : String(count);
      badge.classList.toggle('d-none', count === 0);
      readAll.disabled = count === 0;
      bell.setAttribute('aria-label', count ? 'Thông báo, ' + count + ' chưa đọc' : 'Thông báo');
    });

    Notifications.onNew(function (item) {
      var target = internalPath(item.duongDan);
      OB.toast(item.tieuDe || 'Bạn có thông báo mới', 'info',
        target ? { duration: 6000, link: { text: 'Xem', href: target } } : { duration: 6000 });
      if (bell.getAttribute('aria-expanded') === 'true') { load(true); }
    });

    root.addEventListener('show.bs.dropdown', function () { load(true); });
    more.addEventListener('click', function () { load(false); });
    readAll.addEventListener('click', function () {
      Notifications.markAllRead().then(function () { load(true); }, function (err) {
        if (!Auth.handleAuthError(err)) { OB.toast(err.message, 'danger'); }
      });
    });

    Notifications.refreshUnread();
  }

  function init() {
    if (!Auth.isLoggedIn()) { return; }

    var root = document.querySelector('[data-notify]');
    if (root) { initBell(root); }

    connect();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
