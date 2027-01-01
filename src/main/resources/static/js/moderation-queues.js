/* Trang Kiểm duyệt: các hàng đợi ngắn (đổi thông tin cửa hàng, tựa sách đề xuất, bài đăng, khiếu nại trả hàng). */
(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || !document.getElementById('changeReviewList') || !window.bootstrap) { return; }
  var user = OB.auth.getUser();
  if (!user || (user.vaiTro !== 'QUAN_LY' && user.vaiTro !== 'QUAN_TRI_VIEN')) { return; }

  var esc = OB.escapeHtml;
  var busy = false;
  var pendingAction = null;

  function $(id) { return document.getElementById(id); }
  function toggleError(id, message) { $(id).textContent = message || ''; $(id).classList.toggle('d-none', !message); }
  function date(v) { return v ? new Date(v).toLocaleString('vi-VN') : ''; }
  function image(url) {
    return /^https?:\/\//i.test(url || '')
      ? '<a href="' + esc(url) + '" target="_blank" rel="noopener noreferrer"><img src="' + esc(url) + '" class="img-thumbnail" style="width:84px;height:84px;object-fit:cover" alt="Ảnh" referrerpolicy="no-referrer"></a>' : '';
  }
  function button(queue, action, id, label, css) {
    return '<button type="button" class="btn btn-sm ' + css + '" data-queue="' + queue + '" data-action="' + action + '" data-id="' + esc(id) + '">' + label + '</button>';
  }
  function card(title, sub, body, buttons) {
    return '<div class="border rounded p-3 mb-3"><div class="d-flex flex-wrap justify-content-between gap-2"><div class="fw-semibold text-break">' + title + '</div>' +
      '<span class="small text-muted">' + sub + '</span></div>' + body + '<div class="d-flex flex-wrap gap-2 mt-3">' + buttons + '</div></div>';
  }
  function compare(label, before, after) {
    var changed = (before || '') !== (after || '');
    return '<tr' + (changed ? ' class="table-warning"' : '') + '><th scope="row" class="small">' + label + '</th><td class="small text-break">' + esc(before || '—') +
      '</td><td class="small text-break' + (changed ? ' fw-semibold' : '') + '">' + esc(after || '—') + '</td></tr>';
  }

  var QUEUES = {
    changeReview: {
      url: '/api/store/moderation/store-changes', reasonKey: 'lyDo', count: function (list) { return list.length; },
      render: function (x) {
        return card(esc(x.tenHienTai) + ' <span class="text-muted fw-normal">#' + esc(x.maCH) + '</span>', esc(date(x.ngayGui)),
          '<div class="table-responsive mt-2"><table class="table table-sm mb-0"><thead><tr><th></th><th>Hiện tại</th><th>Thông tin mới</th></tr></thead><tbody>' +
          compare('Tên', x.tenHienTai, x.tenCuaHang) + compare('Địa chỉ', x.diaChiHienTai, x.diaChiCH) +
          compare('Điện thoại', x.soDienThoaiHienTai, x.soDienThoaiCH) + compare('Mô tả', x.moTaHienTai, x.moTa) + '</tbody></table></div>',
          button('changeReview', 'approve', x.maCH, 'Duyệt thay đổi', 'btn-accent') + button('changeReview', 'reject', x.maCH, 'Từ chối', 'btn-outline-danger'));
      }
    },
    titleReview: {
      url: '/api/management/book-titles/proposals', actionUrl: '/api/management/book-titles', reasonKey: 'lyDo', count: function (list) { return list.length; },
      render: function (t) {
        return card(esc(t.tenSach), esc(t.tenCuaHangDeXuat || '') + ' · ' + esc(date(t.ngayTao)),
          '<div class="d-flex gap-3 mt-2">' + image(t.hinhAnhUrl) + '<div class="small"><div>' + esc([t.tacGia, t.nhaXuatBan, t.namXuatBan].filter(Boolean).join(' · ')) +
          '</div><div>' + esc(t.tenDanhMuc) + ' · Giá bìa ' + esc(OB.formatMoney(t.giaGoc)) + '</div><div>Nhãn: ' + esc(OB.bookLabels.summary(t) || 'chưa có') + '</div><div class="text-muted text-break" style="white-space:pre-wrap">' + esc(t.moTaChiTiet || '') + '</div></div></div>',
          button('titleReview', 'approve', t.maTuaSach, 'Duyệt tựa sách', 'btn-accent') + button('titleReview', 'reject', t.maTuaSach, 'Từ chối', 'btn-outline-danger'));
      }
    },
    postReview: {
      url: '/api/management/posts', reasonKey: 'lyDo',
      count: function (list) { return list.filter(function (p) { return p.trangThaiDuyet === 'CHO_DUYET'; }).length; },
      render: function (p) {
        var waiting = p.trangThaiDuyet === 'CHO_DUYET';
        var video = /^https:\/\/res\.cloudinary\.com\//.test(p.videoUrl || '')
          ? '<video src="' + esc(p.videoUrl) + '" controls preload="metadata" playsinline class="rounded mt-2" style="max-width:100%;max-height:320px;background:#171717"></video>' : '';
        return card(esc(p.tieuDe), esc(p.tenCuaHang) + ' · ' + esc(date(p.ngayTao)),
          '<div class="small mt-1">' + (waiting ? '<span class="badge text-bg-warning">Chờ duyệt</span> ' : '<span class="badge text-bg-success">Đang hiển thị</span> ') +
          (p.loai === 'VIDEO' ? (p.kieu === 'QUANG_CAO' ? 'Video quảng cáo' : 'Video giới thiệu') : 'Lật thử sách') + ' · Sách: ' + esc(p.tenSach) + '</div>' + video +
          '<p class="text-break mt-2 mb-0" style="white-space:pre-wrap">' + esc(p.noiDung) + '</p>',
          (waiting ? button('postReview', 'approve', p.maBaiDang, 'Duyệt bài', 'btn-accent') : '') +
          button('postReview', 'reject', p.maBaiDang, waiting ? 'Từ chối' : 'Gỡ bài', 'btn-outline-danger'));
      }
    },
    returnReview: {
      url: '/api/management/returns', reasonKey: 'noiDung',
      count: function (list) { return list.filter(function (x) { return x.yeuCau.trangThai === 'KHIEU_NAI'; }).length; },
      render: function (x) {
        var y = x.yeuCau;
        var disputed = y.trangThai === 'KHIEU_NAI';
        function line(label, value) { return value ? '<div class="small mt-1 text-break"><strong>' + label + ':</strong> ' + esc(value) + '</div>' : ''; }
        return card('Đơn #' + esc(x.maDHCH) + ' · ' + esc(x.tenCuaHang), esc(y.tenTrangThai) + ' · ' + esc(date(y.ngayCapNhat)),
          line('Khách', x.tenKhach + (x.soDienThoaiKhach ? ' · ' + x.soDienThoaiKhach : '')) + line('Giá trị đơn', OB.formatMoney(x.tongTien)) +
          line('Lý do trả', y.lyDo) + line('Cửa hàng phản hồi', y.phanHoiCuaHang || (disputed ? 'Chưa phản hồi' : '')) +
          line('Khách khiếu nại', y.noiDungKhieuNai) + line('Sàn phản hồi', y.phanHoiQuanLy) +
          '<div class="d-flex flex-wrap gap-2 mt-2">' + (y.hinhAnhUrls || []).map(image).join('') + '</div>',
          disputed
            ? button('returnReview', 'accept', x.maDHCH, 'Cho trả hàng', 'btn-accent') + button('returnReview', 'reject', x.maDHCH, 'Bác khiếu nại', 'btn-outline-danger')
            : button('returnReview', 'complete', x.maDHCH, 'Cửa hàng đã nhận lại sách', 'btn-outline-secondary'));
      }
    }
  };

  function load(name) {
    var q = QUEUES[name];
    toggleError(name + 'Error', '');
    return OB.request('GET', q.url).then(function (data) {
      var list = data || [];
      var count = q.count(list);
      $(name + 'List').innerHTML = list.map(q.render).join('');
      $(name + 'Empty').classList.toggle('d-none', list.length > 0);
      $(name + 'Count').textContent = count;
      $(name + 'Count').classList.toggle('d-none', count === 0);
    }).catch(function (err) {
      if (OB.auth.handleAuthError(err)) { return; }
      toggleError(name + 'Error', err.message);
    });
  }
  function loadAll() { Object.keys(QUEUES).forEach(load); }

  function send(name, id, action, body) {
    var q = QUEUES[name];
    return OB.request('POST', (q.actionUrl || q.url) + '/' + id + '/' + action, body).then(function () {
      OB.toast('Đã xử lý.', 'success');
      if (OB.managerRealtime) { OB.managerRealtime.refreshBadges(); }
      return load(name);
    });
  }

  $('moderationContent').addEventListener('click', function (event) {
    var btn = event.target.closest('[data-queue]');
    if (!btn || busy) { return; }
    var name = btn.getAttribute('data-queue');
    var action = btn.getAttribute('data-action');
    var id = btn.getAttribute('data-id');
    // Từ chối và phân xử khiếu nại luôn cần lý do; các việc còn lại chỉ hỏi lại một lần.
    if (action === 'reject' || action === 'accept') {
      pendingAction = { name: name, id: id, action: action };
      $('queueReasonTitle').textContent = btn.textContent;
      $('queueReasonLabel').textContent = name === 'returnReview' ? 'Phản hồi của sàn cho hai bên' : 'Lý do ' + btn.textContent.toLowerCase();
      $('queueReasonText').value = '';
      toggleError('queueReasonError', '');
      window.bootstrap.Modal.getOrCreateInstance($('queueReasonModal')).show();
      return;
    }
    OB.confirm(action === 'complete' ? 'Khách sẽ được hoàn tiền và khoản chi cho cửa hàng bị hủy. Không thể hoàn tác.' : 'Nội dung sẽ có hiệu lực ngay.',
      { title: btn.textContent + '?', confirmText: 'Đồng ý' }).then(function (ok) {
      if (!ok) { return; }
      busy = true;
      send(name, id, action).catch(function (err) {
        if (!OB.auth.handleAuthError(err)) { toggleError(name + 'Error', err.message); }
      }).then(function () { busy = false; });
    });
  });

  $('queueReasonForm').addEventListener('submit', function (event) {
    event.preventDefault();
    if (busy || !pendingAction || !this.reportValidity()) { return; }
    var reason = $('queueReasonText').value.trim();
    if (reason.length < 10) { toggleError('queueReasonError', 'Vui lòng nhập ít nhất 10 ký tự.'); return; }
    var target = pendingAction;
    var body = {};
    body[QUEUES[target.name].reasonKey] = reason;
    busy = true;
    $('queueReasonSubmit').disabled = true;
    send(target.name, target.id, target.action, body).then(function () {
      window.bootstrap.Modal.getOrCreateInstance($('queueReasonModal')).hide();
    }).catch(function (err) {
      if (!OB.auth.handleAuthError(err)) { toggleError('queueReasonError', err.message); }
    }).then(function () { busy = false; $('queueReasonSubmit').disabled = false; });
  });

  // Thông báo và trang Tổng quan dẫn thẳng tới từng thẻ bằng ?tab=...
  var TABS = { books: 'bookReviewTab', changes: 'changeReviewTab', titles: 'titleReviewTab', posts: 'postReviewTab', returns: 'returnReviewTab' };
  var wanted = TABS[new URLSearchParams(window.location.search).get('tab')];
  var trigger = wanted && document.querySelector('[data-bs-target="#' + wanted + '"]');
  if (trigger) { window.bootstrap.Tab.getOrCreateInstance(trigger).show(); }

  loadAll();
  if (OB.notifications) {
    OB.notifications.refreshOn(['THAY_DOI_CUA_HANG_CHO_DUYET', 'TUA_SACH_CHO_DUYET', 'BAI_DANG_CHO_DUYET', 'KHIEU_NAI_TRA_HANG'], loadAll, function () { return !busy; });
  }
})();
