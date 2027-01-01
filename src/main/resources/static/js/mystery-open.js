(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || OB.mystery) { return; }

  var esc = OB.escapeHtml;
  var money = OB.formatMoney;
  var overlay = null;
  var lastFocus = null;
  var opening = false;

  function date(value) {
    return new Date(value).toLocaleString('vi-VN', { hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit', year: 'numeric' });
  }

  function bag(name) {
    return '<svg viewBox="0 0 200 250" aria-hidden="true"><path class="k-rope" d="M70 46C70 4 130 4 130 46"/>'
      + '<path class="k-body" d="M22 46h156l10 196H12Z"/><path class="k-side" d="M152 46h26l10 196h-30Z"/>'
      + '<path class="k-top" d="M22 46l8-9 9 9 9-9 9 9 9-9 9 9 9-9 9 9 9-9 9 9 9-9 9 9 9-9 9 9 9-9 9 9 7-9 6 9v16H21Z"/>'
      + '<rect class="k-label" x="46" y="92" width="98" height="104" rx="4"/><text class="k-mark" x="95" y="155">?</text>'
      + '<rect class="k-band" x="46" y="169" width="98" height="27"/><text class="k-name" x="95" y="187">' + esc(name) + '</text></svg>';
  }

  function type(info) { return info.theLoai || 'Thể loại bất kỳ'; }

  function row(order) {
    var info = order.tuiMu;
    if (!info) { return ''; }
    var text = 'Sách bên trong được giữ kín đến khi bạn nhận hàng và mở túi.';
    var button = '';
    if (info.daMo) {
      text = 'Tổng giá bán lúc đặt: ' + money(info.tongGiaTri) + '.';
    } else if (info.coTheMo) {
      text = 'Túi đã đến tay bạn.' + (order.hanTraHang && new Date(order.hanTraHang) > new Date()
        ? ' Mở túi và kiểm sách trước ' + date(order.hanTraHang) + ', đó là hạn gửi khiếu nại.' : '');
      button = '<button type="button" class="btn btn-accent" data-open-bag="' + order.maDHCH + '">Mở túi</button>';
    }
    return '<div class="mu-row"><i class="bi bi-bag-heart" aria-hidden="true"></i><div><strong>Túi mù sách, ' + esc(type(info)) + '</strong><small>'
      + esc(text) + '</small></div>' + button + '</div>';
  }

  function storeRow(order) {
    var info = order.tuiMu;
    if (!info) { return ''; }
    return '<div class="mu-row"><i class="bi bi-bag-heart" aria-hidden="true"></i><div><strong>Đơn túi mù: đóng gói kín</strong><small>Gói đủ các cuốn dưới đây, không để lộ tên hay bìa sách ra ngoài và không nhắn cho khách biết. Tổng giá bán '
      + money(info.tongGiaTri) + ', khách trả ' + money(info.giaTui) + '.</small></div></div>';
  }

  function price(item) {
    return item.giaGoc === null || item.giaGoc === undefined ? money(item.donGia) + ' × ' + item.soLuong : 'Giá bán ' + money(item.giaGoc);
  }

  function cover(item) {
    var url = typeof item.hinhAnhUrl === 'string' ? item.hinhAnhUrl.trim() : '';
    var safe = /^https?:\/\//i.test(url) || (url.charAt(0) === '/' && url.charAt(1) !== '/');
    return '<div class="mini-cover c' + ((item.maSach || 0) % 6) + '">'
      + (safe ? '<img src="' + esc(url) + '" alt="" referrerpolicy="no-referrer">' : '') + '</div>';
  }

  function close() {
    if (!overlay) { return; }
    overlay.remove();
    overlay = null;
    document.body.style.overflow = '';
    document.removeEventListener('keydown', keydown);
    if (lastFocus && document.contains(lastFocus)) { lastFocus.focus(); }
  }

  function keydown(event) {
    if (!overlay || opening) { return; }
    if (event.key === 'Escape') { close(); }
    if (event.key === 'Tab') {
      event.preventDefault();
      var button = overlay.querySelector('button');
      if (button) { button.focus(); }
    }
  }

  function start(name) {
    lastFocus = document.activeElement;
    overlay = document.createElement('div');
    overlay.className = 'mu-open';
    overlay.setAttribute('role', 'dialog');
    overlay.setAttribute('aria-modal', 'true');
    overlay.setAttribute('aria-labelledby', 'muOpenTitle');
    overlay.innerHTML = '<div class="mu-open-body" aria-live="polite"><h2 id="muOpenTitle" tabindex="-1">Đang mở túi của bạn</h2><div class="mu-bag">' + bag(name) + '</div></div>';
    document.body.appendChild(overlay);
    document.body.style.overflow = 'hidden';
    document.addEventListener('keydown', keydown);
    overlay.querySelector('h2').focus();
  }

  function reveal(order) {
    var books = order.items || [];
    overlay.querySelector('.mu-open-body').innerHTML = '<h2 id="muOpenTitle">' + (books.length > 1 ? 'Trong túi có ' + books.length + ' cuốn' : 'Trong túi có') + '</h2><ul class="mu-books">'
      + books.map(function (item, i) {
        return '<li style="animation-delay:' + (i * 0.18) + 's">' + cover(item) + '<strong>' + esc(item.tenSach) + '</strong><span>' + money(item.giaGoc) + '</span></li>';
      }).join('') + '</ul><div class="mu-total">Tổng giá trị ' + money(order.tuiMu.tongGiaTri) + '</div>'
      + '<p>Sách bị lỗi hoặc thiếu so với danh sách này thì bấm Khiếu nại ở đơn hàng.</p><button type="button" class="btn btn-accent">Xong</button></div>';
    overlay.querySelector('button').addEventListener('click', close);
    overlay.querySelector('button').focus();
  }

  function wait(ms) { return new Promise(function (resolve) { window.setTimeout(resolve, ms); }); }

  function open(id, name, onDone) {
    if (opening) { return; }
    opening = true;
    start(name);
    Promise.all([OB.request('POST', '/api/mystery/orders/' + id + '/open'), wait(1600)]).then(function (result) {
      var order = (result[0].storeOrders || []).find(function (s) { return String(s.maDHCH) === String(id); });
      overlay.classList.add('is-torn');
      return wait(550).then(function () { reveal(order); onDone(); });
    }).catch(function (err) {
      opening = false;
      close();
      if (OB.auth.handleAuthError(err, OB.ROLE_CUSTOMER)) { return; }
      OB.toast(err.message, 'danger', { duration: 5000 });
    }).then(function () { opening = false; });
  }

  function bind(container, find, onDone) {
    container.addEventListener('click', function (event) {
      var button = event.target.closest('button[data-open-bag]');
      if (!button) { return; }
      var id = button.getAttribute('data-open-bag');
      var order = find(id);
      open(id, order && order.tuiMu ? type(order.tuiMu) : '', onDone);
    });
  }

  OB.mystery = { bag: bag, row: row, storeRow: storeRow, price: price, cover: cover, bind: bind };
})();
