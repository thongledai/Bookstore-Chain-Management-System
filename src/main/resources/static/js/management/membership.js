(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || !document.getElementById('memberAdmin')) { return; }

  var Auth = OB.auth;
  var BASE = '/api/management/membership';
  var STATUS = {
    CHO_DIA_CHI: ['Chờ địa chỉ', 'text-bg-secondary'],
    CHO_GUI: ['Chờ gửi', 'text-bg-warning'],
    DANG_GUI: ['Đang gửi', 'text-bg-info'],
    DA_GIAO: ['Đã giao', 'text-bg-success']
  };
  var data = null;
  var editing = null;
  var image = '';
  var busy = false;

  function $(id) { return document.getElementById(id); }
  function esc(value) { return OB.escapeHtml(value === null || value === undefined ? '' : String(value)); }
  function modal(id) { return window.bootstrap.Modal.getOrCreateInstance($(id)); }
  function show(id, visible) { $(id).classList.toggle('d-none', !visible); }
  function number(id) { return $(id).value === '' ? null : Number($(id).value); }
  function badge(active, on, off) {
    return '<span class="badge ' + (active ? 'text-bg-success' : 'text-bg-secondary') + '">' + (active ? on : off) + '</span>';
  }
  function kpi(icon, label, value, note, alert) {
    return '<div class="mg-kpi' + (alert ? ' is-alert' : '') + '"><span class="mg-kpi-icon material-symbols-outlined" aria-hidden="true">' + icon + '</span><span class="mg-kpi-label">'
      + label + '</span><div class="mg-kpi-value">' + value + '</div><span class="mg-kpi-note">' + note + '</span></div>';
  }

  function giftRow(g) {
    var action = '';
    if (g.trangThai === 'CHO_GUI') {
      action = g.tenQua ? '<button type="button" class="btn btn-sm btn-accent text-nowrap" data-send="' + g.maQua + '">Gửi quà</button>'
        : '<button type="button" class="btn btn-sm btn-outline-brown text-nowrap" data-milestone="' + g.maMoc + '">Chọn quà</button>';
    } else if (g.trangThai === 'DANG_GUI') {
      action = '<button type="button" class="btn btn-sm btn-outline-brown text-nowrap" data-done="' + g.maQua + '">Đã giao</button>';
    }
    return '<tr><td><strong>' + esc(g.hoTen) + '</strong><div class="small text-muted">' + esc(g.email) + '</div></td>'
      + '<td>' + (g.nguon === 'SINH_NHAT' ? 'Sinh nhật' : 'Mốc ' + g.soCuon + ' cuốn') + '<div class="small text-muted">' + new Date(g.ngayTao).toLocaleDateString('vi-VN') + '</div></td>'
      + '<td>' + (g.tenQua ? esc(g.tenQua) : '<span class="text-danger">Chưa có quà</span>') + '</td>'
      + '<td>' + (g.diaChi ? esc(g.tenNguoiNhan) + ', ' + esc(g.soDienThoai) + '<div class="small text-muted">' + esc(g.diaChi) + '</div>' : '<span class="text-muted">Khách chưa xác nhận</span>') + '</td>'
      + '<td><span class="badge ' + STATUS[g.trangThai][1] + '">' + STATUS[g.trangThai][0] + '</span>' + (g.maVanDon ? '<div class="small text-muted">' + esc(g.maVanDon) + '</div>' : '') + '</td>'
      + '<td class="text-end">' + action + '</td></tr>';
  }

  function render() {
    var waiting = data.moc.reduce(function (sum, m) { return sum + m.soKhachCho; }, 0);
    $('mmSummary').innerHTML = kpi('group', 'Hội viên còn hạn', data.soHoiVien, 'Tính đến bây giờ')
      + kpi('payments', 'Thu từ gói tháng này', OB.formatMoney(data.doanhThuThang), 'Theo ngày mua')
      + kpi('redeem', 'Quà chờ gửi', data.quaCanGui, 'Khách đã xác nhận địa chỉ', data.quaCanGui > 0)
      + kpi('production_quantity_limits', 'Khách chờ quà thay thế', waiting, waiting ? 'Chọn quà mới cho mốc đã hết' : 'Các mốc đủ quà', waiting > 0);
    var filter = $('mmGiftFilter').value;
    $('mmGifts').innerHTML = data.quaTang.filter(function (g) { return !filter || g.trangThai === filter; }).map(giftRow).join('')
      || '<tr><td colspan="6" class="mg-empty">Không có quà nào ở trạng thái này.</td></tr>';
    $('mmMilestones').innerHTML = data.moc.map(function (m) {
      return '<tr><td><strong>' + m.soCuon + ' cuốn</strong></td><td>' + (m.tenQua ? esc(m.tenQua) : '<span class="text-danger">Chưa chọn quà</span>') + '</td>'
        + '<td class="text-end">' + (m.soLuongTon || '<span class="text-danger">0</span>') + '</td><td class="text-end">' + (m.soKhachCho ? '<strong class="text-danger">' + m.soKhachCho + '</strong>' : '0') + '</td>'
        + '<td>' + badge(m.dangDung, 'Đang dùng', 'Tạm tắt') + '</td><td class="text-end"><button type="button" class="btn btn-sm btn-outline-brown" data-milestone="' + m.maMoc + '">Sửa</button></td></tr>';
    }).join('') || '<tr><td colspan="6" class="mg-empty">Chưa có mốc quà nào.</td></tr>';
    $('mmPlans').innerHTML = data.goi.map(function (p) {
      return '<tr><td><strong>' + esc(p.ten) + '</strong></td><td>' + p.soThang + ' tháng</td><td class="text-end">' + OB.formatMoney(p.gia) + '</td><td>'
        + badge(p.dangBan, 'Đang bán', 'Ngừng bán') + '</td><td class="text-end"><button type="button" class="btn btn-sm btn-outline-brown" data-plan="' + p.maGoi + '">Sửa</button></td></tr>';
    }).join('');
    if (OB.managerShell) { OB.managerShell.touch(); }
  }

  function load() {
    show('mmError', false);
    OB.request('GET', BASE).then(function (result) { data = result; render(); }, function (err) {
      if (Auth.handleAuthError && Auth.handleAuthError(err)) { return; }
      $('mmErrorText').textContent = err.message || 'Không tải được dữ liệu hội viên.';
      show('mmError', true);
    });
  }

  function setImage(url) {
    image = url || '';
    if (image) { $('mmMilestoneImage').setAttribute('src', image); } else { $('mmMilestoneImage').removeAttribute('src'); }
    show('mmMilestoneImage', !!image);
  }

  function openPlan(plan) {
    editing = plan.maGoi;
    $('mmPlanTitle').textContent = 'Sửa ' + plan.ten.toLowerCase();
    OB.money.set($('mmPlanPrice'), plan.gia);
    $('mmPlanActive').checked = plan.dangBan;
    show('mmPlanError', false);
    modal('mmPlanModal').show();
  }

  function openMilestone(m) {
    if (!data) { return; }
    editing = m ? m.maMoc : null;
    $('mmMilestoneTitle').textContent = m ? 'Sửa mốc ' + m.soCuon + ' cuốn' : 'Thêm mốc quà';
    $('mmMilestoneCount').value = m ? m.soCuon : '';
    $('mmMilestoneName').value = m && m.tenQua ? m.tenQua : '';
    $('mmMilestoneText').value = m && m.moTa ? m.moTa : '';
    $('mmMilestoneStock').value = m ? m.soLuongTon : 0;
    $('mmMilestoneActive').checked = m ? m.dangDung : true;
    $('mmMilestoneFile').value = '';
    setImage(m && m.hinhAnhUrl);
    $('mmMilestoneWaiting').textContent = m && m.soKhachCho ? m.soKhachCho + ' khách đang chờ quà của mốc này. Lưu xong, quà được xếp cho họ trước và trừ vào số lượng.' : '';
    show('mmMilestoneWaiting', !!(m && m.soKhachCho));
    show('mmMilestoneError', false);
    modal('mmMilestoneModal').show();
  }

  function openSend(g) {
    editing = g.maQua;
    $('mmSendText').innerHTML = '<strong>' + esc(g.tenQua) + '</strong> gửi cho ' + esc(g.tenNguoiNhan) + ', ' + esc(g.soDienThoai) + '<br>' + esc(g.diaChi);
    $('mmSendCode').value = '';
    show('mmSendError', false);
    modal('mmSendModal').show();
  }

  function save(kind, request, message) {
    if (busy) { return; }
    busy = true;
    $('mm' + kind + 'Save').disabled = true;
    show('mm' + kind + 'Error', false);
    request().then(function (result) {
      data = result;
      render();
      modal('mm' + kind + 'Modal').hide();
      OB.toast(message, 'success');
    }, function (err) {
      $('mm' + kind + 'Error').textContent = err.message;
      show('mm' + kind + 'Error', true);
    }).then(function () { busy = false; $('mm' + kind + 'Save').disabled = false; });
  }

  function uploadImage() {
    var file = $('mmMilestoneFile').files[0];
    if (!file) { return Promise.resolve(); }
    var form = new window.FormData();
    form.append('file', file);
    return OB.request('POST', BASE + '/images', form).then(function (result) {
      setImage(result.hinhAnhUrl);
      $('mmMilestoneFile').value = '';
    });
  }

  function findGift(id) { return data.quaTang.find(function (g) { return g.maQua === Number(id); }); }

  function onClick(event) {
    var button = event.target.closest('button');
    if (!button || !data) { return; }
    if (button.hasAttribute('data-plan')) {
      openPlan(data.goi.find(function (p) { return p.maGoi === Number(button.getAttribute('data-plan')); }));
    } else if (button.hasAttribute('data-milestone')) {
      openMilestone(data.moc.find(function (m) { return m.maMoc === Number(button.getAttribute('data-milestone')); }));
    } else if (button.hasAttribute('data-send')) {
      openSend(findGift(button.getAttribute('data-send')));
    } else if (button.hasAttribute('data-done')) {
      var gift = findGift(button.getAttribute('data-done'));
      OB.confirm('Khách đã nhận được quà này? Sau khi xác nhận, khách sẽ thấy tên quà.', { confirmText: 'Đã giao' }).then(function (ok) {
        if (!ok) { return; }
        OB.request('PUT', BASE + '/gifts/' + gift.maQua + '/status', { trangThai: 'DA_GIAO' }).then(function (result) {
          data = result;
          render();
          OB.toast('Đã cập nhật', 'success');
        }, function (err) { OB.toast(err.message, 'danger', { duration: 5000 }); });
      });
    }
  }

  function init() {
    if (!Auth.isLoggedIn()) { return; }
    if (!Auth.hasRole('QUAN_LY') && !Auth.hasRole('QUAN_TRI_VIEN')) { show('mmDenied', true); return; }
    show('mmContent', true);
    $('mmRetry').addEventListener('click', load);
    $('mmGiftFilter').addEventListener('change', function () { if (data) { render(); } });
    $('mmAddMilestone').addEventListener('click', function () { openMilestone(null); });
    $('mmContent').addEventListener('click', onClick);
    $('mmPlanForm').addEventListener('submit', function (event) {
      event.preventDefault();
      save('Plan', function () {
        return OB.request('PUT', BASE + '/plans/' + editing, { gia: OB.money.get($('mmPlanPrice')), dangBan: $('mmPlanActive').checked });
      }, 'Đã lưu gói');
    });
    $('mmMilestoneForm').addEventListener('submit', function (event) {
      event.preventDefault();
      save('Milestone', function () {
        return uploadImage().then(function () {
          return OB.request(editing ? 'PUT' : 'POST', BASE + '/milestones' + (editing ? '/' + editing : ''), {
            soCuon: number('mmMilestoneCount'), tenQua: $('mmMilestoneName').value, moTa: $('mmMilestoneText').value, hinhAnhUrl: image,
            soLuongTon: number('mmMilestoneStock'), dangDung: $('mmMilestoneActive').checked
          });
        });
      }, 'Đã lưu mốc quà');
    });
    $('mmSendForm').addEventListener('submit', function (event) {
      event.preventDefault();
      save('Send', function () {
        return OB.request('PUT', BASE + '/gifts/' + editing + '/status', { trangThai: 'DANG_GUI', maVanDon: $('mmSendCode').value });
      }, 'Đã chuyển sang Đang gửi');
    });
    load();
  }

  init();
})();
