(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || !document.getElementById('mysteryPage')) { return; }

  var Auth = OB.auth;
  var esc = OB.escapeHtml;
  var money = OB.formatMoney;
  var options = null;
  var carriers = [];
  var vouchers = [];
  var chosen = null;
  var busy = false;

  function $(id) { return document.getElementById(id); }
  function show(id, visible) { $(id).classList.toggle('d-none', !visible); }
  function customer() { return Auth.isLoggedIn() && Auth.hasRole('KHACH_HANG'); }
  function error(message) { $('muFormError').textContent = message || ''; show('muFormError', !!message); }

  function choices() {
    return [{ maDM: null, ten: 'Bất kỳ', conTui: options.conTui }].concat(options.theLoai);
  }

  function carrier() {
    return carriers.find(function (c) { return String(c.maDVVC) === $('muCarrier').value; });
  }

  function voucher() {
    return vouchers.find(function (v) { return v.code === $('muVoucher').value; });
  }

  function voucherLabel(v) {
    return v.code + ', ' + (Number(v.giaTriGiam) >= 1000000 ? 'miễn phí vận chuyển' : 'giảm tối đa ' + money(v.giaTriGiam) + ' phí vận chuyển')
      + (v.daDuDieuKien ? ', hạn ' + new Date(v.ngayKetThuc).toLocaleDateString('vi-VN') : ', cần đơn từ ' + money(v.giaTriDonToiThieu));
  }

  function renderVouchers(list) {
    var current = $('muVoucher').value;
    vouchers = list || [];
    $('muVoucher').innerHTML = '<option value="">' + (vouchers.length ? 'Không dùng voucher' : 'Bạn chưa có voucher vận chuyển') + '</option>'
      + vouchers.map(function (v) {
        return '<option value="' + esc(v.code) + '"' + (v.daDuDieuKien ? '' : ' disabled') + (v.code === current && v.daDuDieuKien ? ' selected' : '') + '>' + esc(voucherLabel(v)) + '</option>';
      }).join('');
    $('muVoucher').disabled = !vouchers.length;
  }

  function renderBag() {
    $('muBag').innerHTML = OB.mystery.bag(chosen && chosen.maDM ? chosen.ten : 'Bất kỳ');
  }

  function renderSummary() {
    var selected = carrier();
    $('muSumPrice').textContent = money(options.giaTui);
    $('muSumShip').textContent = selected ? money(selected.phiVanChuyen || 0) : 'Chưa chọn';
    var ship = selected ? Number(selected.phiVanChuyen || 0) : 0;
    var used = selected && voucher();
    var discount = used ? Math.min(Number(used.giamDuKien || 0), ship) : 0;
    show('muSumDiscountRow', discount > 0);
    $('muSumDiscount').textContent = '- ' + money(discount);
    $('muSumTotal').textContent = money(Number(options.giaTui) + ship - discount);
  }

  function renderSubmit() {
    var soldOut = !options.dangBat || !chosen;
    $('muSubmit').disabled = busy || soldOut || (Auth.isLoggedIn() && !customer());
    $('muSubmit').textContent = !options.dangBat ? 'Tạm ngừng bán' : soldOut ? 'Hết túi' : busy ? 'Đang chọn sách...' : Auth.isLoggedIn() ? 'Đặt túi mù' : 'Đăng nhập để đặt túi';
  }

  function render() {
    var list = choices();
    chosen = list.find(function (c) { return c.conTui && chosen && c.maDM === chosen.maDM; }) || list.find(function (c) { return c.conTui; }) || null;
    $('muPrice').textContent = money(options.giaTui);
    $('muRange').textContent = 'Tổng giá bán sách trong túi từ ' + money(options.giaTriToiThieu) + ' đến ' + money(options.giaTriToiDa) + '.';
    $('muTypes').innerHTML = list.map(function (c, i) {
      return '<label><input type="radio" name="muType" value="' + i + '"' + (c === chosen ? ' checked' : '') + (c.conTui ? '' : ' disabled') + '><span>'
        + esc(c.ten) + (c.conTui ? '' : ' (hết túi)') + '</span></label>';
    }).join('');
    $('muTypeNote').textContent = !options.dangBat ? 'Túi mù sách đang tạm ngừng bán.'
      : !chosen ? 'Hiện chưa ghép được túi nào cho bạn. Bạn quay lại sau nhé.'
        : customer() ? 'BookLoop đã bỏ qua những cuốn bạn từng mua ở đây.' : '';
    var days = options.soNgayKhieuNai;
    $('muRules').innerHTML = '<li><strong>Phí vận chuyển</strong> tính thêm ngoài giá túi, theo đơn vị bạn chọn. Cả túi đến từ một cửa hàng nên chỉ trả một lần phí.</li>'
      + '<li><strong>Hủy đơn:</strong> cửa hàng chưa xác nhận thì hủy được ngay, đã xác nhận thì cần cửa hàng đồng ý. Đơn hủy trước khi giao được hoàn đủ số tiền bạn đã chuyển khoản.</li>'
      + '<li><strong>Đổi trả:</strong> không đổi trả vì không hợp gu. Sách lỗi, thiếu sách hoặc tổng giá bán dưới ' + money(options.giaTriToiThieu)
      + ' thì mở túi và gửi khiếu nại trong ' + days + ' ngày từ khi nhận. Được chấp nhận, bạn gửi trả sách và nhận lại tiền túi, không gồm phí vận chuyển.</li>'
      + '<li><strong>Giữ bí mật:</strong> trước khi bạn mở túi, trang đơn hàng cũng không cho biết tên sách. Túi mù chỉ dùng được voucher giảm phí vận chuyển hoặc freeship, không dùng voucher khác.</li>';
    $('muAgreeText').textContent = 'Tôi đồng ý nhận sách ngẫu nhiên và chính sách đổi trả của túi mù.';
    renderBag();
    renderSummary();
    renderSubmit();
  }

  function renderAccount(addresses, config) {
    show('muFields', customer());
    show('muAgreeRow', customer());
    if (!customer()) {
      if (Auth.isLoggedIn()) { error('Hãy chuyển sang tài khoản khách hàng để đặt túi mù.'); }
      return;
    }
    $('muAddress').innerHTML = addresses.length ? addresses.map(function (a) {
      return '<option value="' + a.maDiaChi + '">' + esc([a.tenNguoiNhan, a.soDienThoai, a.diaChiChiTiet, a.phuongXa, a.tinhThanh].filter(Boolean).join(', ')) + '</option>';
    }).join('') : '<option value="">Bạn chưa có địa chỉ nào</option>';
    show('muTransfer', !!(config && config.chuyenKhoan));
  }

  function loadOptions() {
    return Promise.all([OB.request('GET', '/api/mystery/options'), OB.request('GET', '/api/mystery/vouchers')]).then(function (result) {
      options = result[0];
      renderVouchers(result[1]);
      render();
    });
  }

  function load() {
    Promise.all([
      OB.request('GET', '/api/mystery/options'),
      customer() ? OB.request('GET', '/api/shipping-carriers') : [],
      customer() ? OB.request('GET', '/api/profile/addresses') : [],
      customer() ? OB.request('GET', '/api/payment/config').catch(function () { return null; }) : null,
      customer() ? OB.request('GET', '/api/mystery/vouchers').catch(function () { return []; }) : []
    ]).then(function (result) {
      options = result[0];
      carriers = result[1] || [];
      $('muCarrier').innerHTML = '<option value="">Chọn đơn vị vận chuyển</option>' + carriers.map(function (c) {
        return '<option value="' + c.maDVVC + '">' + esc(c.tenDonVi) + ', ' + money(c.phiVanChuyen || 0) + '</option>';
      }).join('');
      renderAccount(result[2] || [], result[3]);
      renderVouchers(result[4]);
      render();
    }, function (err) {
      if (Auth.handleAuthError(err)) { return; }
      $('muError').textContent = err.message;
      show('muError', true);
    });
  }

  $('muTypes').addEventListener('change', function (event) {
    chosen = choices()[Number(event.target.value)];
    renderBag();
    $('muBag').classList.remove('is-picked');
    void $('muBag').offsetWidth;
    $('muBag').classList.add('is-picked');
    error('');
    renderSubmit();
  });
  $('muCarrier').addEventListener('change', function () { error(''); renderSummary(); });

  $('muVoucher').addEventListener('change', function () { error(''); renderSummary(); });

  $('muForm').addEventListener('submit', function (event) {
    event.preventDefault();
    if (busy || !options || !chosen) { return; }
    if (!Auth.isLoggedIn()) { Auth.redirectToLogin('/tui-mu'); return; }
    if (!$('muAddress').value) { error('Hãy thêm địa chỉ nhận hàng trước khi đặt.'); return; }
    if (!$('muCarrier').value) { error('Hãy chọn đơn vị vận chuyển.'); $('muCarrier').focus(); return; }
    if (!$('muAgree').checked) { error('Hãy xem và đồng ý với chính sách đổi trả của túi mù.'); $('muAgree').focus(); return; }
    var transfer = document.querySelector('input[name="muPay"]:checked').value === 'CHUYEN_KHOAN';
    error('');
    busy = true;
    renderSubmit();
    OB.request('POST', transfer ? '/api/mystery/sessions' : '/api/mystery/orders', {
      maDM: chosen.maDM,
      maDiaChi: Number($('muAddress').value),
      maDVVC: Number($('muCarrier').value),
      ghiChu: $('muNote').value.trim() || null,
      codeVoucher: $('muVoucher').value || null
    }).then(function (result) {
      window.location.href = transfer ? '/payment/pay?maPhien=' + encodeURIComponent(result.maPhien)
        : '/order-success?maDH=' + encodeURIComponent(result.maDH);
    }, function (err) {
      busy = false;
      renderSubmit();
      if (Auth.handleAuthError(err)) { return; }
      error(err.message);
      loadOptions().catch(function () { });
    });
  });

  load();
})();
