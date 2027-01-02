(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || !document.getElementById('shopMysteryPage')) { return; }

  var Auth = OB.auth;
  var ROLE = 'CHU_CUA_HANG';
  var BASE = '/api/store/mystery';
  var esc = OB.escapeHtml;
  var money = OB.formatMoney;
  var data = null;
  var busy = false;
  var filter = '';

  function $(id) { return document.getElementById(id); }
  function show(id, visible) { $(id).classList.toggle('d-none', !visible); }

  function renderJoin() {
    var fee = Number(data.phiSanMacDinh);
    var receive = Math.round(Number(data.giaTui) * (100 - fee) / 100);
    var html = '<div class="mu-join"><div><h2>' + (data.dangThamGia ? 'Cửa hàng đang tham gia' : data.canDongYLai ? 'Điều kiện túi mù đã thay đổi' : 'Điều kiện tham gia') + '</h2>'
      + '<p>Khách trả <strong>' + money(data.giaTui) + '</strong> cho túi có tổng giá bán từ ' + money(data.giaTriToiThieu) + ' trở lên, nên khách đảm bảo không lỗ'
        + '. Bạn nhận tiền theo giá túi, thường thấp hơn giá niêm yết. Mỗi túi không ghép quá ' + money(data.giaTriToiDa) + ' để bạn không phải giảm quá sâu.</p>'
      + '<p>Phí sàn mặc định ' + fee.toLocaleString('vi-VN') + '%, thể loại có mức riêng thì tính theo mức đó. Với mức mặc định, mỗi túi giao thành công bạn nhận <strong>' + money(receive) + '</strong>.</p></div>'
      + '<div><h2>Khi có đơn</h2><p>Danh sách sách hiện trong trang Đơn hàng. Hãy gói kín và không báo trước tên sách cho khách.</p>'
      + '<p>Sách lỗi, thiếu hoặc tổng giá bán dưới ' + money(data.giaTriToiThieu) + ' thì khách được khiếu nại và hoàn tiền túi.</p>';
    if (data.dangThamGia) {
      html += '<button type="button" class="btn btn-outline-brown" data-leave>Ngừng tham gia</button>';
    } else {
      html += '<label class="mu-agree"><input type="checkbox" id="smAgree"><span>Tôi đồng ý bán túi mù với giá, mức giá trị và phí sàn ở trên.</span></label>'
        + '<button type="button" class="btn btn-accent" data-join>' + (data.canDongYLai ? 'Đồng ý điều kiện mới' : 'Tham gia túi mù') + '</button>';
    }
    $('smJoin').innerHTML = html + '</div></div>';
  }

  function matches(b, name) { return !name || (b.soLuongTuiMu > 0) === (name === 'in'); }

  function renderFilter() {
    $('smFilter').querySelectorAll('[data-filter]').forEach(function (chip) {
      var name = chip.getAttribute('data-filter');
      chip.classList.toggle('active', name === filter);
      chip.setAttribute('aria-pressed', String(name === filter));
      chip.querySelector('span').textContent = '(' + data.sach.filter(function (b) { return matches(b, name); }).length + ')';
    });
  }

  function renderBooks() {
    renderFilter();
    var keyword = $('smKeyword').value.trim().toLocaleLowerCase('vi');
    var list = data.sach.filter(function (b) { return matches(b, filter) && (!keyword || b.tenSach.toLocaleLowerCase('vi').indexOf(keyword) !== -1); });
    var total = data.sach.reduce(function (sum, b) { return sum + Math.min(b.soLuongTuiMu, b.soLuongTon); }, 0);
    $('smShelfText').textContent = !data.dangThamGia ? 'Đồng ý điều kiện ở trên để bắt đầu chọn sách.'
      : total ? total + ' cuốn đang chờ được ghép túi.' + (data.dangBat ? '' : ' Sàn đang tạm ngừng bán túi mù.') : 'Chưa có cuốn nào. Nhập số lượng rồi bấm Lưu.';
    $('smBooks').innerHTML = list.map(function (b) {
      var off = !data.dangThamGia || (!b.ghepDuoc && !b.soLuongTuiMu);
      return '<li>' + OB.mystery.cover(b) + '<div><strong>' + esc(b.tenSach) + '</strong><small>' + esc(b.danhMuc) + ', ' + money(b.giaBan) + ', còn ' + b.soLuongTon + ' cuốn</small>'
        + (b.ghepDuoc ? '' : '<small>Giá cao hơn mức tối đa của túi nên không ghép được.</small>') + '</div>'
        + '<form class="mu-qty" data-book="' + b.maSach + '" novalidate><input type="number" class="form-control" min="0" max="' + b.soLuongTon + '" value="' + b.soLuongTuiMu
        + '" aria-label="Số cuốn đưa vào túi mù của ' + esc(b.tenSach) + '"' + (off ? ' disabled' : '') + '><button type="submit" class="btn btn-outline-brown"' + (off ? ' disabled' : '') + '>Lưu</button></form></li>';
    }).join('') || '<li class="d-block text-muted">' + (keyword ? 'Không tìm thấy sách nào.' : filter === 'in' ? 'Chưa có cuốn nào trong túi mù.' : filter === 'out' && data.sach.length ? 'Mọi cuốn đều đã đưa vào túi mù.' : 'Cửa hàng chưa có sách nào đang bán.') + '</li>';
  }

  function render() { renderJoin(); renderBooks(); }

  function fail(err) {
    if (Auth.handleAuthError(err, ROLE)) { return; }
    $('smError').textContent = err.message;
    show('smError', true);
  }

  function run(method, path, body, message) {
    if (busy) { return; }
    busy = true;
    OB.request(method, BASE + path, body).then(function (result) {
      data = result;
      render();
      OB.toast(message, 'success');
    }, function (err) {
      if (Auth.handleAuthError(err, ROLE)) { return; }
      OB.toast(err.message, 'danger', { duration: 5000 });
    }).then(function () { busy = false; });
  }

  $('smJoin').addEventListener('click', function (event) {
    if (event.target.closest('[data-join]')) {
      if (!$('smAgree').checked) { OB.toast('Hãy đánh dấu đồng ý điều kiện trước.', 'warning'); return; }
      run('POST', '/join', null, 'Cửa hàng đã tham gia túi mù.');
    } else if (event.target.closest('[data-leave]')) {
      OB.confirm('Ngừng tham gia túi mù? Sách của bạn không được ghép vào túi mới, đơn đã đặt vẫn phải giao.', { confirmText: 'Ngừng tham gia' }).then(function (ok) {
        if (ok) { run('POST', '/leave', null, 'Đã ngừng tham gia túi mù.'); }
      });
    }
  });
  $('smBooks').addEventListener('submit', function (event) {
    event.preventDefault();
    var value = event.target.querySelector('input').value;
    if (!/^\d+$/.test(value)) { OB.toast('Nhập số lượng từ 0 trở lên.', 'warning'); return; }
    run('PUT', '/books/' + event.target.getAttribute('data-book'), { soLuong: Number(value) }, 'Đã lưu số lượng.');
  });
  $('smFilter').addEventListener('click', function (event) {
    var chip = event.target.closest('[data-filter]');
    if (!chip || !data) { return; }
    filter = chip.getAttribute('data-filter');
    renderBooks();
  });
  $('smKeyword').addEventListener('input', function () { if (data) { renderBooks(); } });

  if (!Auth.isLoggedIn()) { Auth.redirectToLogin('/store/mystery'); return; }
  var owner = Auth.hasRole(ROLE);
  show('smDenied', !owner);
  show('smContent', owner);
  if (owner) { OB.request('GET', BASE).then(function (result) { data = result; render(); }, fail); }
})();
