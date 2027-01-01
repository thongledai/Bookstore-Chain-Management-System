(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || !document.getElementById('bingoAdmin')) { return; }

  var Auth = OB.auth;
  var BASE = '/api/management/bingo';
  var LEVELS = { DE: 'Dễ', VUA: 'Vừa', KHO: 'Khó' };
  var HINTS = {
    FREESHIP: 'Giảm phí vận chuyển của đơn, không vượt quá giá trị tối đa.',
    VOUCHER: 'Giảm thẳng vào tiền hàng của đơn đạt mức tối thiểu.',
    TUI_MU: 'Khi mở túi, BookLoop chọn ngẫu nhiên một cuốn đang bán không quá giá trị tối đa và tặng voucher bằng giá cuốn đó.'
  };
  var data = null;
  var editing = null;
  var busy = false;

  function $(id) { return document.getElementById(id); }
  function esc(value) { return OB.escapeHtml(value === null || value === undefined ? '' : String(value)); }
  function modal(id) { return window.bootstrap.Modal.getOrCreateInstance($(id)); }
  function show(id, visible) { $(id).classList.toggle('d-none', !visible); }
  function options(list) {
    return list.map(function (o) { return '<option value="' + esc(o.ma) + '">' + esc(o.nhan) + '</option>'; }).join('');
  }
  function status(active) {
    return '<span class="badge ' + (active ? 'text-bg-success' : 'text-bg-secondary') + '">' + (active ? 'Đang dùng' : 'Tạm tắt') + '</span>';
  }

  function render() {
    $('bgSummary').innerHTML = data.tongHop.map(function (s) {
      var low = s.lamDuoc < s.canCo;
      return '<div class="mg-kpi' + (low ? ' is-alert' : '') + '"><span class="mg-kpi-icon material-symbols-outlined" aria-hidden="true">grid_on</span><span class="mg-kpi-label">Ô ' + esc(s.nhan.toLowerCase())
        + ' làm được</span><div class="mg-kpi-value">' + s.lamDuoc + '</div><span class="mg-kpi-note">'
        + (low ? 'Thiếu ' + (s.canCo - s.lamDuoc) + ', chưa tạo được bảng mới' : 'Mỗi bảng cần ' + s.canCo) + '</span></div>';
    }).join('');

    var level = $('bgLevelFilter').value;
    $('bgTasks').innerHTML = data.nhiemVu.filter(function (t) { return !level || t.cap === level; }).map(function (t) {
      return '<tr><td><strong>' + esc(t.tieuDe) + '</strong></td><td>' + LEVELS[t.cap] + '</td><td>' + esc(t.dienGiai) + '</td>'
        + '<td class="text-end">' + (t.soSachKhop || '<span class="text-danger">0</span>') + '</td><td>' + status(t.dangDung) + '</td>'
        + '<td class="text-end"><button type="button" class="btn btn-sm btn-outline-brown" data-task="' + t.maNV + '">Sửa</button></td></tr>';
    }).join('') || '<tr><td colspan="6" class="mg-empty">Chưa có nhiệm vụ nào.</td></tr>';

    $('bgRewards').innerHTML = data.phanThuong.map(function (r) {
      return '<tr><td><strong>' + esc(r.ten) + '</strong></td><td>' + r.soOKho + '</td><td class="text-end">' + OB.formatMoney(r.giaTri)
        + '</td><td class="text-end">' + (r.loai === 'TUI_MU' ? 'Bằng giá sách' : OB.formatMoney(r.donToiThieu)) + '</td><td class="text-end">' + r.soNgayHan
        + ' ngày</td><td>' + status(r.dangDung) + '</td><td class="text-end"><button type="button" class="btn btn-sm btn-outline-brown" data-reward="'
        + r.maCHT + '">Sửa</button></td></tr>';
    }).join('') || '<tr><td colspan="7" class="mg-empty">Chưa có mức thưởng nào.</td></tr>';
    if (OB.managerShell) { OB.managerShell.touch(); }
  }

  function load() {
    show('bgError', false);
    OB.request('GET', BASE).then(function (result) {
      data = result;
      $('bgTaskType').innerHTML = options(data.dieuKien);
      $('bgRewardType').innerHTML = options(data.loaiThuong);
      render();
    }, function (err) {
      if (Auth.handleAuthError && Auth.handleAuthError(err)) { return; }
      $('bgErrorText').textContent = err.message || 'Không tải được cấu hình Bingo.';
      show('bgError', true);
    });
  }

  function valueKind() {
    var type = $('bgTaskType').value;
    return data.dieuKien.find(function (c) { return c.ma === type; }).kieuGiaTri;
  }

  function renderValue(value) {
    var kind = valueKind();
    var list = { DANH_MUC: data.danhMuc, TRINH_DO: data.trinhDo, MUC_DICH: data.mucDich }[kind];
    show('bgValueBox', kind !== 'KHONG');
    var price = /^GIA_/.test($('bgTaskType').value);
    show('bgTaskNumberBox', kind === 'SO');
    show('bgTaskUnit', price);
    OB.money.toggle($('bgTaskNumber'), price);
    show('bgTaskChoice', !!list);
    $('bgValueLabel').setAttribute('for', list ? 'bgTaskChoice' : 'bgTaskNumber');
    if (list) {
      $('bgTaskChoice').innerHTML = options(list);
      if (value) { $('bgTaskChoice').value = value; }
    } else {
      OB.money.set($('bgTaskNumber'), value || '');
    }
  }

  function openTask(task) {
    if (!data) { return; }
    editing = task ? task.maNV : null;
    $('bgTaskTitle').textContent = task ? 'Sửa nhiệm vụ' : 'Thêm nhiệm vụ';
    $('bgTaskName').value = task ? task.tieuDe : '';
    $('bgTaskType').value = task ? task.loai : data.dieuKien[0].ma;
    $('bgTaskLevel').value = task ? task.cap : 'DE';
    $('bgTaskActive').checked = task ? task.dangDung : true;
    renderValue(task ? task.giaTri : '');
    show('bgTaskError', false);
    modal('bgTaskModal').show();
  }

  function renderRewardType() {
    var type = $('bgRewardType').value;
    $('bgRewardHint').textContent = HINTS[type] || '';
    show('bgRewardMinBox', type !== 'TUI_MU');
  }

  function openReward(reward) {
    if (!data) { return; }
    editing = reward ? reward.maCHT : null;
    $('bgRewardTitle').textContent = reward ? 'Sửa mức thưởng' : 'Thêm mức thưởng';
    $('bgRewardType').value = reward ? reward.loai : 'VOUCHER';
    $('bgRewardName').value = reward ? reward.ten : '';
    $('bgRewardHard').value = reward ? reward.soOKho : 0;
    $('bgRewardDays').value = reward ? reward.soNgayHan : 30;
    OB.money.set($('bgRewardValue'), reward ? reward.giaTri : '');
    OB.money.set($('bgRewardMin'), reward ? reward.donToiThieu : 0);
    $('bgRewardActive').checked = reward ? reward.dangDung : true;
    renderRewardType();
    show('bgRewardError', false);
    modal('bgRewardModal').show();
  }

  function number(id) { return OB.money.get($(id)); }

  function blankToEmpty(value) { return value === null ? '' : value; }

  function save(kind, path, body) {
    if (busy) { return; }
    busy = true;
    $('bg' + kind + 'Save').disabled = true;
    OB.request(editing ? 'PUT' : 'POST', BASE + path + (editing ? '/' + editing : ''), body).then(function (result) {
      data = result;
      render();
      modal('bg' + kind + 'Modal').hide();
      OB.toast('Đã lưu', 'success');
    }, function (err) {
      $('bg' + kind + 'Error').textContent = err.message;
      show('bg' + kind + 'Error', true);
    }).then(function () { busy = false; $('bg' + kind + 'Save').disabled = false; });
  }

  function init() {
    if (!Auth.isLoggedIn()) { return; }
    if (!Auth.hasRole('QUAN_LY') && !Auth.hasRole('QUAN_TRI_VIEN')) { show('bgDenied', true); return; }
    show('bgContent', true);
    $('bgRetry').addEventListener('click', load);
    $('bgLevelFilter').addEventListener('change', function () { if (data) { render(); } });
    $('bgAddTask').addEventListener('click', function () { openTask(null); });
    $('bgAddReward').addEventListener('click', function () { openReward(null); });
    $('bgTaskType').addEventListener('change', function () { renderValue(''); });
    $('bgRewardType').addEventListener('change', renderRewardType);
    $('bgTasks').addEventListener('click', function (event) {
      var button = event.target.closest('[data-task]');
      if (button) { openTask(data.nhiemVu.find(function (t) { return t.maNV === Number(button.getAttribute('data-task')); })); }
    });
    $('bgRewards').addEventListener('click', function (event) {
      var button = event.target.closest('[data-reward]');
      if (button) { openReward(data.phanThuong.find(function (r) { return r.maCHT === Number(button.getAttribute('data-reward')); })); }
    });
    $('bgTaskForm').addEventListener('submit', function (event) {
      event.preventDefault();
      var kind = valueKind();
      save('Task', '/tasks', {
        tieuDe: $('bgTaskName').value, loai: $('bgTaskType').value, cap: $('bgTaskLevel').value, dangDung: $('bgTaskActive').checked,
        giaTri: kind === 'KHONG' ? '' : kind === 'SO' ? String(blankToEmpty(number('bgTaskNumber'))) : $('bgTaskChoice').value
      });
    });
    $('bgRewardForm').addEventListener('submit', function (event) {
      event.preventDefault();
      save('Reward', '/rewards', {
        soOKho: number('bgRewardHard'), loai: $('bgRewardType').value, ten: $('bgRewardName').value, giaTri: number('bgRewardValue'),
        donToiThieu: $('bgRewardType').value === 'TUI_MU' ? 0 : number('bgRewardMin'), soNgayHan: number('bgRewardDays'),
        dangDung: $('bgRewardActive').checked
      });
    });
    load();
  }

  init();
})();
