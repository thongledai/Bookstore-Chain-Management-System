/* Trang cửa hàng: đề xuất tựa sách chưa có trên sàn và theo dõi kết quả duyệt. */
(function () {
  'use strict';

  var OB = window.BookLoop;
  var form = document.getElementById('proposeTitleForm');
  if (!OB || !form) { return; }

  var ROLE = 'CHU_CUA_HANG';
  var BASE = '/api/store/me/books';
  var MAX_IMAGE = 10 * 1024 * 1024;
  var esc = OB.escapeHtml;
  var busy = false;
  var LABELS = { CHO_DUYET: ['Chờ duyệt', 'warning'], DA_DUYET: ['Đã duyệt', 'success'], TU_CHOI: ['Từ chối', 'danger'] };

  function $(id) { return document.getElementById(id); }
  function text(id) { return $(id).value.trim(); }
  function showError(message) {
    $('proposeTitleError').textContent = message || '';
    $('proposeTitleError').classList.toggle('d-none', !message);
  }

  function row(t) {
    var label = LABELS[t.trangThaiDuyet] || [t.trangThaiDuyet, 'secondary'];
    return '<div class="border rounded p-2 mb-2"><div class="d-flex justify-content-between gap-2"><div class="fw-semibold text-break">' + esc(t.tenSach) + '</div>' +
      '<span class="badge text-bg-' + label[1] + ' align-self-start">' + esc(label[0]) + '</span></div>' +
      '<div class="small text-muted">' + esc([t.tacGia, t.nhaXuatBan, t.namXuatBan, t.tenDanhMuc].filter(Boolean).join(' · ')) + '</div>' +
      (t.lyDoTuChoi ? '<div class="small text-danger">Lý do: ' + esc(t.lyDoTuChoi) + '</div>' : '') + '</div>';
  }

  function loadProposals() {
    $('titleProposalsList').innerHTML = '<p class="small text-muted">Đang tải...</p>';
    return OB.request('GET', BASE + '/titles/proposals').then(function (data) {
      $('titleProposalsList').innerHTML = (data || []).map(row).join('') || '<p class="small text-muted mb-0">Bạn chưa đề xuất tựa sách nào.</p>';
    }).catch(function (err) {
      if (OB.auth.handleAuthError(err, ROLE)) { return; }
      $('titleProposalsList').innerHTML = '<p class="small text-danger">' + esc(err.message) + '</p>';
    });
  }

  function loadCategories() {
    if ($('proposeCategory').options.length > 1) { return; }
    OB.request('GET', '/api/books/categories').then(function (items) {
      $('proposeCategory').innerHTML = '<option value="">Chọn danh mục</option>' + (items || []).map(function (c) {
        return '<option value="' + esc(c.maDM) + '">' + esc(c.tenDanhMuc) + '</option>';
      }).join('');
    }).catch(function (err) { showError(err.message); });
  }

  function open() {
    showError('');
    loadCategories();
    loadProposals();
    window.bootstrap.Modal.getOrCreateInstance($('titleProposalsModal')).show();
  }

  $('titleProposalsOpen').addEventListener('click', open);
  $('proposeTitleOpen').addEventListener('click', function () {
    // Bootstrap không hỗ trợ hai hộp thoại chồng nhau: đóng hộp đăng sách rồi mới mở hộp đề xuất.
    var bookModal = $('sellerBookModal');
    var keyword = text('bookTitleSearch');
    bookModal.addEventListener('hidden.bs.modal', function () {
      open();
      if (keyword && !text('proposeName')) { $('proposeName').value = keyword; }
    }, { once: true });
    window.bootstrap.Modal.getOrCreateInstance(bookModal).hide();
  });

  form.addEventListener('submit', function (event) {
    event.preventDefault();
    if (busy || !form.reportValidity()) { return; }
    var file = $('proposeImage').files[0];
    if (['image/jpeg', 'image/png', 'image/webp'].indexOf(file.type) === -1) { showError('Vui lòng chọn ảnh JPEG, PNG hoặc WebP.'); return; }
    if (file.size > MAX_IMAGE) { showError('Ảnh không được vượt quá 10 MB.'); return; }
    var body = {
      maDM: Number($('proposeCategory').value),
      tenSach: text('proposeName'),
      tacGia: text('proposeAuthor'),
      nhaXuatBan: text('proposePublisher'),
      namXuatBan: Number(text('proposeYear')),
      giaGoc: Number(text('proposePrice')),
      moTaChiTiet: text('proposeDesc')
    };
    var labels = OB.bookLabels.read(form.querySelector('[data-book-labels]'));
    if (!labels) { showError('Vui lòng chọn ít nhất một mục đích đọc.'); return; }
    Object.assign(body, labels);
    busy = true;
    showError('');
    $('proposeTitleSubmit').disabled = true;
    var data = new window.FormData();
    data.append('file', file);
    OB.request('POST', BASE + '/images', data).then(function (uploaded) {
      body.hinhAnhUrl = uploaded.hinhAnhUrl;
      return OB.request('POST', BASE + '/titles', body);
    }).then(function () {
      form.reset();
      OB.toast('Đã gửi đề xuất tựa sách.', 'success');
      return loadProposals();
    }).catch(function (err) {
      if (OB.auth.handleAuthError(err, ROLE)) { return; }
      showError(err.message);
    }).then(function () { busy = false; $('proposeTitleSubmit').disabled = false; });
  });
})();
