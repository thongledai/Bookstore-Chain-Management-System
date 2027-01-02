/* Trang Kiểm duyệt: đổi thông tin cửa hàng, tựa đề xuất, bài đăng, khiếu nại */
(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || !document.getElementById('changeReviewList') || !window.bootstrap) { return; }
  var user = OB.auth.getUser();
  if (!user || (user.vaiTro !== 'QUAN_LY' && user.vaiTro !== 'QUAN_TRI_VIEN')) { return; }

  var esc = OB.escapeHtml;
  var content = document.getElementById('moderationContent');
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
      '<span class="small text-muted">' + sub + '</span></div>' + body + (buttons ? '<div class="d-flex flex-wrap gap-2 mt-3">' + buttons + '</div>' : '') + '</div>';
  }
  function statusBadge(status, approvedText) {
    if (status === 'CHO_DUYET') { return '<span class="badge text-bg-warning">Chờ duyệt</span>'; }
    if (status === 'TU_CHOI') { return '<span class="badge text-bg-danger">Từ chối</span>'; }
    return '<span class="badge text-bg-success">' + approvedText + '</span>';
  }
  function reason(item) {
    return item.trangThaiDuyet === 'TU_CHOI' && item.lyDoTuChoi
      ? '<div class="small mt-2 text-break"><strong>Lý do:</strong> ' + esc(item.lyDoTuChoi) + '</div>' : '';
  }

  var STYLES = { GIOI_THIEU: 'Video giới thiệu', QUANG_CAO: 'Video quảng cáo', TRICH_DOAN: 'Trích đoạn', COT_TRUYEN: 'Cốt truyện', TOM_TAT: 'Tóm tắt' };

  function postCard(queue, p) {
    var waiting = p.trangThaiDuyet === 'CHO_DUYET';
    var video = /^https:\/\/res\.cloudinary\.com\//.test(p.videoUrl || '')
      ? '<video src="' + esc(p.videoUrl) + '" controls preload="metadata" playsinline class="rounded mt-2" style="max-width:100%;max-height:320px;background:#171717"></video>' : '';
    return card(esc(p.tieuDe), esc(p.tenCuaHang) + ' · ' + esc(date(p.ngayTao)),
      '<div class="small mt-1">' + statusBadge(p.trangThaiDuyet, 'Đang hiển thị') + ' ' + esc(STYLES[p.kieu] || '') + ' · Sách: ' + esc(p.tenSach) + '</div>' + video +
      '<p class="text-break mt-2 mb-0" style="max-height:20rem;overflow-y:auto;white-space:pre-wrap">' + esc(p.noiDung) + '</p>' + reason(p),
      (waiting ? button(queue, 'approve', p.maBaiDang, 'Duyệt bài', 'btn-accent') : '') +
      (p.trangThaiDuyet === 'TU_CHOI' ? '' : button(queue, 'reject', p.maBaiDang, waiting ? 'Từ chối' : 'Gỡ bài', 'btn-outline-danger')));
  }
  function compare(label, before, after) {
    var changed = (before || '') !== (after || '');
    return '<tr' + (changed ? ' class="table-warning"' : '') + '><th scope="row" class="small">' + label + '</th><td class="small text-break">' + esc(before || '—') +
      '</td><td class="small text-break' + (changed ? ' fw-semibold' : '') + '">' + esc(after || '—') + '</td></tr>';
  }

  var QUEUES = {
    changeReview: {
      url: '/api/store/moderation/store-changes', reasonKey: 'lyDo',
      render: function (x) {
        return card(esc(x.tenHienTai) + ' <span class="text-muted fw-normal">#' + esc(x.maCH) + '</span>', esc(date(x.ngayGui)),
          '<div class="table-responsive mt-2"><table class="table table-sm mb-0"><thead><tr><th></th><th>Hiện tại</th><th>Thông tin mới</th></tr></thead><tbody>' +
          compare('Tên', x.tenHienTai, x.tenCuaHang) + compare('Địa chỉ', x.diaChiHienTai, x.diaChiCH) +
          compare('Điện thoại', x.soDienThoaiHienTai, x.soDienThoaiCH) + compare('Mô tả', x.moTaHienTai, x.moTa) + '</tbody></table></div>',
          button('changeReview', 'approve', x.maCH, 'Duyệt thay đổi', 'btn-accent') + button('changeReview', 'reject', x.maCH, 'Từ chối', 'btn-outline-danger'));
      }
    },
    titleReview: {
      url: '/api/management/book-titles/proposals', actionUrl: '/api/management/book-titles', reasonKey: 'lyDo', paged: true,
      render: function (t) {
        return card(esc(t.tenSach), esc(t.tenCuaHangDeXuat || '') + ' · ' + esc(date(t.ngayTao)),
          '<div class="small mt-1">' + statusBadge(t.trangThaiDuyet, 'Đã duyệt') + '</div><div class="d-flex gap-3 mt-2">' + image(t.hinhAnhUrl) + '<div class="small"><div>' + esc([t.tacGia, t.nhaXuatBan, t.namXuatBan].filter(Boolean).join(' · ')) +
          '</div><div>' + esc(t.tenDanhMuc) + ' · Giá bìa ' + esc(OB.formatMoney(t.giaGoc)) + '</div><div>Nhãn: ' + esc(OB.bookLabels.summary(t) || 'chưa có') + '</div><div class="text-muted text-break" style="white-space:pre-wrap">' + esc(t.moTaChiTiet || '') + '</div></div></div>' + reason(t),
          t.trangThaiDuyet === 'CHO_DUYET'
            ? button('titleReview', 'approve', t.maTuaSach, 'Duyệt tựa sách', 'btn-accent') + button('titleReview', 'reject', t.maTuaSach, 'Từ chối', 'btn-outline-danger') : '');
      }
    },
    videoReview: { url: '/api/management/posts', params: { loai: 'VIDEO' }, reasonKey: 'lyDo', paged: true, render: function (p) { return postCard('videoReview', p); } },
    peekReview: { url: '/api/management/posts', params: { loai: 'LAT_THU' }, reasonKey: 'lyDo', paged: true, render: function (p) { return postCard('peekReview', p); } },
    returnReview: {
      url: '/api/management/returns', reasonKey: 'noiDung', paged: true,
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
            : y.trangThai === 'CHAP_NHAN' ? button('returnReview', 'complete', x.maDHCH, 'Cửa hàng đã nhận lại sách', 'btn-outline-secondary') : '');
      }
    }
  };

  function filtersOf(name) {
    var filters = {};
    Array.prototype.forEach.call($(name + 'Filter').elements, function (field) {
      var value = field.name ? field.value.trim() : '';
      if (value) { filters[field.name] = value; }
    });
    if (filters.trangThai === 'TAT_CA') { delete filters.trangThai; filters.tatCa = true; }
    return filters;
  }

  function urlOf(name) {
    var q = QUEUES[name];
    if (!q.paged) { return q.url; }
    var query = new URLSearchParams(Object.assign({ page: q.page }, q.params, q.filters));
    return q.url + '?' + query.toString();
  }

  function showPage(name, data) {
    var q = QUEUES[name];
    q.totalPages = data.totalPages;
    $(name + 'Summary').textContent = data.totalElements + ' mục · Trang ' + (data.totalPages ? data.page + 1 : 0) + ' / ' + data.totalPages;
    $(name + 'Prev').disabled = q.page <= 0;
    $(name + 'Next').disabled = q.page + 1 >= data.totalPages;
  }

  function load(name) {
    var q = QUEUES[name];
    if (!document.body.contains(content)) { return Promise.resolve(); }
    var version = q.version = (q.version || 0) + 1;
    toggleError(name + 'Error', '');
    if (q.paged) {
      $(name + 'Empty').classList.add('d-none');
      $(name + 'Loading').classList.toggle('d-none', !!$(name + 'List').children.length);
      $(name + 'Prev').disabled = true;
      $(name + 'Next').disabled = true;
    }
    return OB.request('GET', urlOf(name)).then(function (data) {
      if (version !== q.version || !document.body.contains(content)) { return; }
      if (q.paged && q.page > 0 && q.page >= data.totalPages) {
        q.page = Math.max(0, data.totalPages - 1);
        return load(name);
      }
      var list = (q.paged ? data.content : data) || [];
      $(name + 'List').innerHTML = list.map(q.render).join('');
      $(name + 'Empty').classList.toggle('d-none', list.length > 0);
      if (q.paged) { showPage(name, data); $(name + 'Loading').classList.add('d-none'); }
    }).catch(function (err) {
      if (version !== q.version || OB.auth.handleAuthError(err)) { return; }
      if (q.paged) {
        $(name + 'List').innerHTML = '';
        $(name + 'Summary').textContent = '';
        $(name + 'Loading').classList.add('d-none');
      }
      toggleError(name + 'Error', err.message);
    });
  }
  function loadAll() { Object.keys(QUEUES).forEach(load); }

  function setupFilter(name) {
    var q = QUEUES[name];
    var form = $(name + 'Filter');
    function apply() {
      q.page = 0;
      q.filters = filtersOf(name);
      load(name);
    }
    q.page = 0;
    q.filters = filtersOf(name);
    form.addEventListener('submit', function (event) { event.preventDefault(); apply(); });
    form.addEventListener('reset', function () { window.setTimeout(apply, 0); });
    Array.prototype.forEach.call(form.querySelectorAll('select'), function (select) { select.addEventListener('change', apply); });
    $(name + 'Prev').addEventListener('click', function () { q.page -= 1; load(name); });
    $(name + 'Next').addEventListener('click', function () { q.page += 1; load(name); });
  }

  function loadCategories() {
    OB.request('GET', '/api/management/categories').then(function (list) {
      var select = $('titleReviewCategory');
      if (!select) { return; }
      (list || []).forEach(function (c) { select.add(new Option(c.tenDanhMuc, c.maDM)); });
    }, function () { });
  }

  function send(name, id, action, body) {
    var q = QUEUES[name];
    return OB.request('POST', (q.actionUrl || q.url) + '/' + id + '/' + action, body).then(function () {
      OB.toast('Đã xử lý.', 'success');
      if (OB.managerRealtime) { OB.managerRealtime.refreshBadges(); }
      return load(name);
    });
  }

  content.addEventListener('click', function (event) {
    var btn = event.target.closest('[data-queue]');
    if (!btn || busy) { return; }
    var name = btn.getAttribute('data-queue');
    var action = btn.getAttribute('data-action');
    var id = btn.getAttribute('data-id');
    // Từ chối và khiếu nại thì phải ghi lý do, còn lại chỉ hỏi lại một lần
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
    if (reason.length < 10) { toggleError('queueReasonError', 'Bạn viết ít nhất 10 ký tự.'); return; }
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

  // Vào thẳng từng tab bằng ?tab=...
  var TABS = { books: 'bookReviewTab', changes: 'changeReviewTab', titles: 'titleReviewTab', posts: 'postReviewTab', videos: 'videoReviewTab', peeks: 'peekReviewTab', returns: 'returnReviewTab' };
  function showTab(id) {
    var trigger = id && document.querySelector('[data-bs-target="#' + id + '"]');
    if (trigger) { window.bootstrap.Tab.getOrCreateInstance(trigger).show(); }
  }
  var tab = new URLSearchParams(window.location.search).get('tab');
  if (tab === 'videos' || tab === 'peeks') { showTab('postReviewTab'); }
  showTab(TABS[tab]);

  Object.keys(QUEUES).filter(function (name) { return QUEUES[name].paged; }).forEach(setupFilter);
  loadCategories();
  loadAll();
  if (OB.managerRealtime) { OB.managerRealtime.refreshBadges(); }
  if (OB.notifications) {
    OB.notifications.refreshOn(['THAY_DOI_CUA_HANG_CHO_DUYET', 'TUA_SACH_CHO_DUYET', 'BAI_DANG_CHO_DUYET', 'KHIEU_NAI_TRA_HANG'], loadAll, function () { return !busy; });
  }
})();
