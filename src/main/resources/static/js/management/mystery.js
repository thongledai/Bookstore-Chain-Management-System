(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || !document.getElementById('mysteryAdmin')) { return; }

  var Auth = OB.auth;
  var BASE = '/api/management/mystery';
  var CLOSED = ['DA_HUY', 'DA_HOAN_TRA'];
  var data = null;
  var busy = false;

  function $(id) { return document.getElementById(id); }
  function esc(value) { return OB.escapeHtml(value === null || value === undefined ? '' : String(value)); }
  function show(id, visible) { $(id).classList.toggle('d-none', !visible); }
  function kpi(icon, label, value, note, alert) {
    return '<div class="mg-kpi' + (alert ? ' is-alert' : '') + '"><span class="mg-kpi-icon material-symbols-outlined" aria-hidden="true">' + icon + '</span><span class="mg-kpi-label">'
      + label + '</span><div class="mg-kpi-value">' + value + '</div><span class="mg-kpi-note">' + note + '</span></div>';
  }
  function badge(text, style) { return '<span class="badge text-bg-' + style + '">' + esc(text) + '</span>'; }

  function matches(o, filter) {
    if (filter === 'KHIEU_NAI') { return !!o.khieuNai; }
    if (filter === 'HUY') { return CLOSED.indexOf(o.trangThai) !== -1; }
    if (filter === 'DANG') { return o.trangThai !== 'DA_GIAO' && CLOSED.indexOf(o.trangThai) === -1; }
    return !filter || o.trangThai === filter;
  }

  function orderRow(o) {
    var style = o.trangThai === 'DA_GIAO' ? 'success' : CLOSED.indexOf(o.trangThai) !== -1 ? 'secondary' : 'warning';
    return '<tr><td><strong>#' + o.maDHCH + '</strong><div class="small text-muted">' + new Date(o.ngayTao).toLocaleDateString('vi-VN') + '</div></td><td>' + esc(o.khachHang) + '</td><td>' + esc(o.cuaHang) + '</td>'
      + '<td>' + o.sach.map(esc).join('<br>') + '<div class="small text-muted">' + esc(o.theLoai || 'Thể loại bất kỳ') + '</div></td>'
      + '<td class="text-end text-nowrap">' + OB.formatMoney(o.tongGiaTri) + '<div class="small text-muted">Khách trả ' + OB.formatMoney(o.giaTui) + '</div></td>'
      + '<td>' + badge(o.tenTrangThai, style) + (o.trangThai === 'DA_GIAO' ? '<div class="small text-muted">' + (o.daMo ? 'Khách đã mở túi' : 'Khách chưa mở túi') + '</div>' : '') + '</td>'
      + '<td>' + (o.khieuNai ? '<strong>' + esc(o.khieuNai) + '</strong><div class="small text-muted">' + esc(o.lyDoKhieuNai) + '</div>'
        + (o.choSanXuLy ? '<a class="btn btn-sm btn-accent mt-1 text-nowrap" href="/store-moderation?tab=returns">Xử lý</a>' : '') : '<span class="text-muted">Không có</span>') + '</td></tr>';
  }

  function renderOrders() {
    var filter = $('myFilter').value;
    $('myOrders').innerHTML = data.donHang.filter(function (o) { return matches(o, filter); }).map(orderRow).join('')
      || '<tr><td colspan="7" class="mg-empty">' + (filter ? 'Không có đơn nào khớp bộ lọc.' : 'Chưa có đơn túi mù nào.') + '</td></tr>';
  }

  function render() {
    $('mySummary').innerHTML = kpi('payments', 'Doanh thu túi mù', OB.formatMoney(data.doanhThu), 'Từ đơn đã giao, sàn thu ' + OB.formatMoney(data.phiSan))
      + kpi('task_alt', 'Túi đã giao', data.donDaGiao, 'Không tính đơn đã hoàn trả')
      + kpi('local_shipping', 'Túi đang xử lý', data.donDangXuLy, 'Từ lúc đặt đến khi giao xong')
      + kpi('report', 'Khiếu nại đang mở', data.khieuNai, data.khieuNai ? 'Gồm cả đơn cửa hàng đang xem' : 'Không có khiếu nại', data.khieuNai > 0);
    $('myActive').checked = data.dangBat;
    OB.money.set($('myPrice'), data.giaTui);
    OB.money.set($('myMin'), data.giaTriToiThieu);
    OB.money.set($('myMax'), data.giaTriToiDa);
    $('myShops').innerHTML = data.cuaHang.map(function (s) {
      return '<tr><td><strong>' + esc(s.tenCuaHang) + '</strong></td><td class="text-end">' + s.soSach + '</td><td>'
        + (s.dangThamGia ? badge('Đang tham gia', 'success') : s.daDongY ? badge('Chờ đồng ý điều kiện mới', 'warning') : badge('Đã ngừng', 'secondary')) + '</td></tr>';
    }).join('') || '<tr><td colspan="3" class="mg-empty">Chưa có cửa hàng nào tham gia.</td></tr>';
    renderOrders();
    if (OB.managerShell) { OB.managerShell.touch(); }
  }

  function load() {
    show('myError', false);
    OB.request('GET', BASE).then(function (result) { data = result; render(); }, function (err) {
      if (Auth.handleAuthError && Auth.handleAuthError(err)) { return; }
      $('myErrorText').textContent = err.message || 'Không tải được dữ liệu túi mù.';
      show('myError', true);
    });
  }

  function formError(message) { $('myFormError').textContent = message || ''; show('myFormError', !!message); }

  function init() {
    var allowed = Auth.isLoggedIn() && (Auth.hasRole('QUAN_LY') || Auth.hasRole('QUAN_TRI_VIEN'));
    show('myDenied', !allowed);
    show('myContent', allowed);
    if (!allowed) { return; }
    $('myForm').addEventListener('submit', function (event) {
      event.preventDefault();
      if (busy || !data) { return; }
      var body = { dangBat: $('myActive').checked, giaTui: OB.money.get($('myPrice')), giaTriToiThieu: OB.money.get($('myMin')), giaTriToiDa: OB.money.get($('myMax')) };
      if (!body.giaTui || !body.giaTriToiThieu || !body.giaTriToiDa) { formError('Hãy nhập đủ giá túi và khoảng giá trị.'); return; }
      if (body.giaTriToiThieu < body.giaTui) { formError('Giá trị tối thiểu phải từ giá túi trở lên để khách không lỗ.'); return; }
      if (body.giaTriToiThieu > body.giaTriToiDa) { formError('Giá trị tối thiểu không được lớn hơn giá trị tối đa.'); return; }
      formError('');
      busy = true;
      $('mySave').disabled = true;
      OB.request('PUT', BASE + '/config', body).then(function (result) {
        data = result;
        render();
        OB.toast('Đã lưu cấu hình túi mù.', 'success');
      }, function (err) { formError(err.message); }).then(function () { busy = false; $('mySave').disabled = false; });
    });
    $('myFilter').addEventListener('change', function () { if (data) { renderOrders(); } });
    $('myRetry').addEventListener('click', load);
    load();
  }

  init();
})();
