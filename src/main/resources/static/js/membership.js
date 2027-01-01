(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || !document.getElementById('memberPage')) { return; }

  var Auth = OB.auth;
  var esc = OB.escapeHtml;
  var BASE = '/api/membership';
  var EVENTS = ['HOI_VIEN_KICH_HOAT', 'HOI_VIEN_QUA', 'HOI_VIEN_CO_SACH'];
  var COLORS = ['#D9BE86', '#94A65D', '#C4573F', '#F5EFE3', '#E0A33A'];
  var GIFT_TEXT = {
    CHO_GUI: 'Đang chuẩn bị quà',
    DANG_GUI: 'Quà đang trên đường đến bạn',
    DA_GIAO: 'Bạn đã nhận quà'
  };
  var plans = null;
  var state = null;
  var target = null;
  var partyGift = null;
  var lastFocus = null;
  var busy = false;

  function $(id) { return document.getElementById(id); }
  function show(id, visible) { $(id).classList.toggle('d-none', !visible); }
  function modal() { return window.bootstrap.Modal.getOrCreateInstance($('mbAddressModal')); }
  function date(value) { return new Date(value).toLocaleDateString('vi-VN'); }
  function customer() { return Auth.isLoggedIn() && Auth.hasRole('KHACH_HANG'); }

  function boxSvg() {
    return '<div class="mb-box"><svg viewBox="0 0 100 100" aria-hidden="true">'
      + '<rect class="b-body" x="16" y="42" width="68" height="50" rx="4"/><rect class="b-ribbon" x="44" y="42" width="12" height="50"/>'
      + '<g class="b-lid"><rect x="10" y="28" width="80" height="17" rx="4"/><rect class="b-ribbon" x="44" y="28" width="12" height="17"/>'
      + '<path class="b-ribbon" d="M50 28C38 28 27 22 30 14c3-7 15-2 20 14Zm0 0c12 0 23-6 20-14-3-7-15-2-20 14Z"/></g></svg></div>';
  }

  function renderPlans() {
    var month = plans.goi.find(function (p) { return p.soThang === 1; });
    var active = state && state.dangHoatDong;
    $('mbPlans').innerHTML = plans.goi.map(function (p) {
      var saved = month && p.soThang > 1 ? month.gia * p.soThang - p.gia : 0;
      var note = p.soThang === 1 ? 'Dùng trong 1 tháng' : 'Dùng trong ' + p.soThang + ' tháng'
        + (saved > 0 ? ', rẻ hơn ' + OB.formatMoney(saved) + ' so với mua từng tháng' : '');
      return '<article class="mb-plan"><h2>' + esc(p.ten) + '</h2><strong>' + OB.formatMoney(p.gia) + '</strong><small>' + esc(note)
        + '</small><button type="button" class="btn btn-accent" data-plan="' + p.maGoi + '"' + (plans.nhanChuyenKhoan ? '' : ' disabled') + '>'
        + (active ? 'Gia hạn' : 'Chọn gói này') + '</button></article>';
    }).join('');
    var notice = !plans.nhanChuyenKhoan ? 'Sàn chưa bật thanh toán chuyển khoản nên chưa mua được gói.'
      : Auth.isLoggedIn() && !customer() ? 'Hãy chuyển sang tài khoản khách hàng để mua gói.' : '';
    $('mbNotice').textContent = notice;
    show('mbNotice', !!notice);
  }

  function renderStatus() {
    if (!state || (!state.dangHoatDong && !state.ketThuc)) { return; }
    $('mbStatus').innerHTML = state.dangHoatDong
      ? 'Bạn là hội viên đến hết ngày <strong>' + date(state.ketThuc) + '</strong>. Gia hạn sớm thì thời gian được cộng nối tiếp.'
      : 'Hội viên của bạn đã hết hạn ngày <strong>' + date(state.ketThuc) + '</strong>. Số cuốn đã tích vẫn được giữ, gia hạn là tính tiếp.';
  }

  function milestones() {
    return state ? state.moc : plans.moc.map(function (n) { return { soCuon: n }; });
  }

  function stepHtml(step, previous, count) {
    var reached = !!step.trangThai;
    var fill = Math.max(0, Math.min(1, (count - previous) / (step.soCuon - previous)));
    var ready = step.trangThai === 'CHO_DIA_CHI';
    var picture = step.tenQua && step.hinhAnhUrl ? '<img class="mb-step-img" src="' + esc(step.hinhAnhUrl) + '" alt="">' : boxSvg();
    var body;
    if (step.tenQua) {
      body = '<span class="mb-step-name">' + esc(step.tenQua) + '</span>' + (step.moTa ? '<small>' + esc(step.moTa) + '</small>' : '');
    } else {
      body = ready
        ? '<button type="button" class="btn btn-sm btn-accent" data-gift="' + step.maQua + '">Xác nhận địa chỉ</button>'
        : '<small>' + (reached ? GIFT_TEXT[step.trangThai] : count < step.soCuon ? 'Còn ' + (step.soCuon - count) + ' cuốn' : 'Gia hạn để mở hộp này') + '</small>'
          + (step.trangThai === 'CHO_GUI' ? '<button type="button" class="btn btn-sm btn-link p-0" data-gift="' + step.maQua + '">Đổi địa chỉ</button>' : '')
          + (step.maVanDon ? '<small>Mã vận đơn ' + esc(step.maVanDon) + '</small>' : '');
    }
    return '<li class="mb-step' + (reached ? ' is-reached' : '') + (ready ? ' is-ready' : '') + '">' + picture
      + '<span class="mb-step-bar"><i style="width:' + Math.round(fill * 100) + '%"></i></span><span class="mb-step-dot">' + step.soCuon + ' cuốn</span>'
      + body + '</li>';
  }

  function renderTrack() {
    var steps = milestones();
    var count = state ? state.soCuon : 0;
    var previous = 0;
    $('mbTrack').innerHTML = steps.map(function (step) {
      var html = stepHtml(step, previous, count);
      previous = step.soCuon;
      return html;
    }).join('');
    if (!state) { return; }
    var next = steps.find(function (s) { return !s.trangThai && s.soCuon > count; });
    $('mbTrackText').innerHTML = 'Bạn đã tích <strong>' + count + ' cuốn</strong>. '
      + (next ? 'Còn <strong>' + (next.soCuon - count) + ' cuốn</strong> để mở quà bí mật.' : 'Bạn đã đi hết các mốc hiện có.');
  }

  function ticket(icon, title, text, voucher) {
    var uses = '';
    if (voucher) {
      for (var i = 0; i < voucher.tong; i++) { uses += '<i class="' + (i < voucher.conLai ? 'is-left' : '') + '"></i>'; }
      uses = '<div class="mb-uses" role="img" aria-label="Còn ' + voucher.conLai + ' trên ' + voucher.tong + ' lượt">' + uses + '</div>';
    }
    return '<article class="mb-ticket' + (voucher && !voucher.conLai ? ' is-off' : '') + '"><div class="mb-ticket-side"><i class="bi ' + icon + '" aria-hidden="true"></i></div>'
      + '<div class="mb-ticket-body"><h3>' + title + '</h3><p>' + (voucher ? 'Còn ' + voucher.conLai + '/' + voucher.tong + ' lượt' : text) + '</p>' + uses
      + (voucher && voucher.conLai ? '<button type="button" class="mb-code" data-copy="' + esc(voucher.code) + '" title="Sao chép mã">' + esc(voucher.code) + '</button>' : '')
      + '</div></article>';
  }

  function renderBenefits() {
    var benefit = state && state.quyenLoi;
    $('mbBenefits').innerHTML = ticket('bi-truck', 'Miễn phí vận chuyển', '3 lượt mỗi tháng', benefit && benefit.freeship)
      + ticket('bi-ticket-perforated', 'Voucher 10.000 đ', '2 voucher mỗi tháng', benefit && benefit.voucher);
    $('mbBenefitText').textContent = benefit
      ? 'Dùng đến ' + date(benefit.ketThuc) + ', không cộng sang tháng sau. Mã có sẵn trong mục Voucher sàn khi đặt hàng, một đơn dùng được cả mã freeship lẫn voucher 10.000 đ.'
      : 'Lượt không dùng hết sẽ không cộng sang tháng sau.';
  }

  function isoDay(day) {
    return day.getFullYear() + '-' + ('0' + (day.getMonth() + 1)).slice(-2) + '-' + ('0' + day.getDate()).slice(-2);
  }

  function yesterday() {
    var day = new Date();
    day.setDate(day.getDate() - 1);
    return isoDay(day);
  }

  function showDay(iso) { return iso ? iso.slice(0, 10).split('-').reverse().join('/') : ''; }

  function readDay(text) {
    var parts = /^(\d{1,2})\/(\d{1,2})\/(\d{4})$/.exec(text.trim());
    if (!parts) { return null; }
    var day = new Date(Number(parts[3]), Number(parts[2]) - 1, Number(parts[1]));
    if (day.getMonth() !== Number(parts[2]) - 1 || day.getDate() !== Number(parts[1])) { return null; }
    var iso = isoDay(day);
    return iso >= '1900-01-01' && iso <= yesterday() ? iso : null;
  }

  function maskDay(text) {
    var clean = text.replace(/[.\-\s]/g, '/').replace(/[^\d/]/g, '').replace(/\/{2,}/g, '/');
    if (/^\d{3,}$/.test(clean)) {
      clean = clean.slice(0, 2) + '/' + clean.slice(2, 4) + (clean.length > 4 ? '/' + clean.slice(4) : '');
    }
    return /^(\d{2}|\d{1,2}\/\d{2})$/.test(clean) ? clean + '/' : clean.slice(0, 10);
  }

  function birthdayForm(value, label) {
    return '<form id="mbBirthdayForm" class="mb-birthday-form" novalidate><div><label for="mbBirthdayInput" class="form-label">Ngày sinh của bạn</label>'
      + '<div class="mb-date"><input type="text" id="mbBirthdayInput" class="form-control" inputmode="numeric" autocomplete="bday" maxlength="10" placeholder="dd/mm/yyyy" aria-describedby="mbBirthdayError" value="' + esc(showDay(value)) + '">'
      + '<input type="date" id="mbBirthdayPicker" tabindex="-1" aria-hidden="true" min="1900-01-01" max="' + yesterday() + '" value="' + esc(value || '') + '">'
      + '<button type="button" data-pick-day aria-label="Chọn ngày trên lịch"><i class="bi bi-calendar3" aria-hidden="true"></i></button></div></div>'
      + '<button type="submit" class="btn btn-outline-brown">' + label + '</button>'
      + '<p id="mbBirthdayError" class="mb-date-error" role="alert"></p></form>';
  }

  function renderBirthday() {
    var text = 'Trong tháng sinh nhật, hội viên được chọn một bookmark hoặc một túi mù sách. Mỗi năm một lần.';
    var birthday = state && state.sinhNhat;
    var html = '<p class="mb-plain">' + text + '</p>';
    if (birthday && birthday.trangThai) {
      html = '<p class="mb-plain">Quà năm nay: <strong>' + esc(birthday.quaDaChon) + '</strong>. ' + GIFT_TEXT[birthday.trangThai] + '.'
        + (birthday.maVanDon ? ' Mã vận đơn ' + esc(birthday.maVanDon) + '.' : '') + '</p>';
    } else if (state && state.dangHoatDong) {
      if (birthday.dungThang) {
        html = '<p class="mb-plain">Chúc mừng sinh nhật! Quà của bạn đang chờ, nhận được đến hết tháng này.</p>'
          + '<button type="button" class="btn btn-accent" data-birthday>Nhận quà sinh nhật</button>';
      } else {
        html += birthdayForm(birthday.ngaySinh, birthday.ngaySinh ? 'Lưu lại' : 'Lưu ngày sinh');
      }
    }
    $('mbBirthday').innerHTML = html;
  }

  function renderHolds() {
    var holds = state ? state.giuSach : [];
    $('mbHolds').innerHTML = holds.length ? '<ul class="mb-holds">' + holds.map(function (h) {
      var held = h.trangThai === 'DANG_GIU';
      return '<li><div><a href="/books/' + h.maSach + '">' + esc(h.tenSach) + '</a><small>'
        + (held ? 'Giữ cho bạn đến ' + new Date(h.giuDen).toLocaleString('vi-VN', { hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit' })
          : 'Đang chờ hàng, bạn đứng thứ ' + h.viTri) + '</small></div>'
        + (held ? '<button type="button" class="btn btn-sm btn-accent" data-add-to-cart data-buy-now data-so-luong="1" data-ma-sach="' + h.maSach + '">Mua ngay</button>'
          : '<button type="button" class="btn btn-sm btn-outline-brown" data-unhold="' + h.maSach + '">Bỏ chờ</button>') + '</li>';
    }).join('') + '</ul>'
      : '<p class="mb-plain">Gặp cuốn đang hết hàng, hội viên bấm "Giữ cho tôi khi có lại" ở trang sách. Khi cửa hàng nhập thêm, BookLoop giữ cho bạn một cuốn trong 24 giờ trước khi mở bán.</p>';
  }

  function celebrated(id) {
    try { return window.localStorage.getItem('bookloop-gift-' + id) === '1'; } catch (e) { return true; }
  }

  function celebrate() {
    var gift = state.moc.find(function (s) { return s.trangThai === 'CHO_DIA_CHI' && !celebrated(s.maQua); });
    if (!gift || partyGift) { return; }
    try { window.localStorage.setItem('bookloop-gift-' + gift.maQua, '1'); } catch (e) { return; }
    partyGift = gift.maQua;
    lastFocus = document.activeElement;
    $('mbPartyTitle').textContent = 'Bạn vừa chạm mốc ' + gift.soCuon + ' cuốn!';
    $('mbPartyBox').innerHTML = boxSvg();
    var pieces = '';
    for (var i = 0; i < 60; i++) {
      var angle = Math.random() * Math.PI * 2;
      var reach = 140 + Math.random() * 380;
      pieces += '<i style="background:' + COLORS[i % COLORS.length] + ';--x:' + Math.round(Math.cos(angle) * reach) + 'px;--y:'
        + Math.round(Math.sin(angle) * reach + 120) + 'px;--r:' + Math.round(Math.random() * 900 - 450) + 'deg"></i>';
    }
    $('mbConfetti').innerHTML = pieces;
    show('mbParty', true);
    $('mbPartyGo').focus();
  }

  function closeParty() {
    show('mbParty', false);
    $('mbConfetti').innerHTML = '';
    partyGift = null;
    if (lastFocus && lastFocus.focus) { lastFocus.focus(); }
  }

  function render() {
    renderPlans();
    renderStatus();
    renderTrack();
    renderBenefits();
    renderBirthday();
    renderHolds();
    if (state) { celebrate(); }
  }

  function fail(err) {
    if (Auth.handleAuthError && Auth.handleAuthError(err)) { return; }
    $('mbError').textContent = err.message;
    show('mbError', true);
  }

  function load() {
    show('mbError', false);
    return Promise.all([
      OB.request('GET', BASE + '/plans'),
      customer() ? OB.request('GET', BASE) : Promise.resolve(null)
    ]).then(function (result) {
      plans = result[0];
      state = result[1];
      render();
    }, fail);
  }

  function run(method, path, body, done) {
    if (busy) { return; }
    busy = true;
    OB.request(method, BASE + path, body).then(function (result) { done(result); }, function (err) {
      OB.toast(err.message, 'danger', { duration: 5000 });
    }).then(function () { busy = false; });
  }

  function openAddress(next) {
    target = next;
    $('mbAddressTitle').textContent = next.birthday ? 'Nhận quà sinh nhật' : 'Gửi quà bí mật đến đâu?';
    show('mbGiftChoice', !!next.birthday);
    show('mbAddressError', false);
    $('mbAddressSave').disabled = true;
    $('mbAddresses').innerHTML = '<p class="text-muted mb-0">Đang tải địa chỉ...</p>';
    modal().show();
    OB.request('GET', '/api/profile/addresses').then(function (list) {
      $('mbAddresses').innerHTML = list.length ? list.map(function (a, i) {
        return '<label><input type="radio" name="mbAddress" value="' + a.maDiaChi + '"' + (i === 0 ? ' checked' : '') + '><span><strong>' + esc(a.tenNguoiNhan)
          + '</strong> ' + esc(a.soDienThoai) + '<small>' + esc([a.diaChiChiTiet, a.phuongXa, a.tinhThanh].filter(Boolean).join(', ')) + '</small></span></label>';
      }).join('') : '<p class="mb-0">Bạn chưa có địa chỉ nào. Thêm một địa chỉ rồi quay lại nhận quà.</p>';
      $('mbAddressSave').disabled = !list.length;
    }, function (err) {
      $('mbAddresses').innerHTML = '';
      $('mbAddressError').textContent = err.message;
      show('mbAddressError', true);
    });
  }

  function submitAddress(event) {
    event.preventDefault();
    var address = document.querySelector('input[name="mbAddress"]:checked');
    if (!address || busy) { return; }
    busy = true;
    $('mbAddressSave').disabled = true;
    var body = { maDiaChi: Number(address.value) };
    if (target.birthday) { body.loai = document.querySelector('input[name="mbGift"]:checked').value; }
    OB.request(target.birthday ? 'POST' : 'PUT', BASE + (target.birthday ? '/birthday-gift' : '/gifts/' + target.gift + '/address'), body).then(function (result) {
      state = result;
      modal().hide();
      render();
      OB.toast('Đã xác nhận. Quà sẽ được gửi đến địa chỉ bạn chọn.', 'success');
    }, function (err) {
      $('mbAddressError').textContent = err.message;
      show('mbAddressError', true);
    }).then(function () { busy = false; $('mbAddressSave').disabled = false; });
  }

  function onClick(event) {
    var plan = event.target.closest('[data-plan]');
    var gift = event.target.closest('[data-gift]');
    var copy = event.target.closest('[data-copy]');
    var unhold = event.target.closest('[data-unhold]');
    if (plan) {
      if (!Auth.isLoggedIn()) { Auth.redirectToLogin(); return; }
      if (!customer()) { OB.toast('Hãy chuyển sang tài khoản khách hàng để mua gói.', 'warning'); return; }
      run('POST', '/purchase', { maGoi: Number(plan.getAttribute('data-plan')) }, function (session) {
        window.location.href = '/payment/pay?maPhien=' + encodeURIComponent(session.maPhien);
      });
    } else if (gift) {
      openAddress({ gift: Number(gift.getAttribute('data-gift')) });
    } else if (event.target.closest('[data-pick-day]')) {
      var picker = $('mbBirthdayPicker');
      picker.value = readDay($('mbBirthdayInput').value) || '';
      if (picker.showPicker) { picker.showPicker(); } else { picker.focus(); picker.click(); }
    } else if (event.target.closest('[data-birthday]')) {
      openAddress({ birthday: true });
    } else if (copy && window.navigator.clipboard) {
      window.navigator.clipboard.writeText(copy.getAttribute('data-copy')).then(function () { OB.toast('Đã chép mã', 'success'); }, function () { });
    } else if (unhold) {
      run('DELETE', '/holds/' + unhold.getAttribute('data-unhold'), undefined, load);
    }
  }

  function birthdayError(message) {
    $('mbBirthdayError').textContent = message;
    $('mbBirthdayInput').classList.toggle('is-invalid', !!message);
  }

  $('memberPage').addEventListener('click', onClick);
  $('memberPage').addEventListener('input', function (event) {
    if (event.target.id !== 'mbBirthdayInput') { return; }
    birthdayError('');
    if (!/^delete/.test(event.inputType || '')) { event.target.value = maskDay(event.target.value); }
  });
  $('memberPage').addEventListener('change', function (event) {
    if (event.target.id !== 'mbBirthdayPicker' || !event.target.value) { return; }
    $('mbBirthdayInput').value = showDay(event.target.value);
    birthdayError('');
  });
  $('memberPage').addEventListener('submit', function (event) {
    if (event.target.id !== 'mbBirthdayForm') { return; }
    event.preventDefault();
    var day = readDay($('mbBirthdayInput').value);
    birthdayError(day ? '' : 'Ngày sinh chưa đúng. Bạn nhập theo kiểu ngày/tháng/năm, ví dụ 10/01/2006.');
    if (!day) { $('mbBirthdayInput').focus(); return; }
    run('PUT', '/birthday', { ngaySinh: day }, function (result) {
      state = result;
      render();
      OB.toast('Đã lưu ngày sinh', 'success');
    });
  });
  $('mbAddressForm').addEventListener('submit', submitAddress);
  $('mbPartyGo').addEventListener('click', function () { var id = partyGift; closeParty(); openAddress({ gift: id }); });
  $('mbPartyClose').addEventListener('click', closeParty);
  $('mbParty').addEventListener('keydown', function (event) {
    if (event.key === 'Escape') { closeParty(); }
    if (event.key === 'Tab') {
      event.preventDefault();
      (document.activeElement === $('mbPartyGo') ? $('mbPartyClose') : $('mbPartyGo')).focus();
    }
  });
  if (OB.notifications && OB.notifications.refreshOn && customer()) {
    OB.notifications.refreshOn(EVENTS, load, function () { return !busy && !document.querySelector('.modal.show'); });
  }
  load();
})();
