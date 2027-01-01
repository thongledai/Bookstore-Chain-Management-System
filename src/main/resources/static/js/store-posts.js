/* Trang "Bài đăng & video" của cửa hàng: đăng, sửa, xóa bài. Mọi bài mới hoặc vừa sửa đều chờ quản lý duyệt. */
(function () {
  'use strict';

  var OB = window.BookLoop;
  var form = document.getElementById('postForm');
  if (!OB || !OB.posts || !form) { return; }

  var ROLE = 'CHU_CUA_HANG';
  var BASE = '/api/store/me/posts';
  var MAX_VIDEO = 50 * 1024 * 1024;
  var STYLES = { VIDEO: ['GIOI_THIEU', 'QUANG_CAO'], LAT_THU: ['TRICH_DOAN', 'COT_TRUYEN', 'TOM_TAT'] };
  var STATUS = { CHO_DUYET: ['Chờ duyệt', 'warning'], DA_DUYET: ['Đang hiển thị', 'success'], TU_CHOI: ['Không được hiển thị', 'danger'] };
  var esc = OB.escapeHtml;
  var posts = [];
  var editing = null;
  var busy = false;
  var page = 0;
  var preview = null;

  function $(id) { return document.getElementById(id); }
  function visible(id, show) { $(id).classList.toggle('d-none', !show); }
  function error(id, text) { $(id).textContent = text || ''; visible(id, !!text); }
  function type() { return form.elements.loai.value; }
  function failed(err, id) { if (!OB.auth.handleAuthError(err, ROLE)) { error(id, err.message); } }

  function syncType() {
    var video = type() === 'VIDEO';
    $('postStyle').innerHTML = STYLES[type()].map(function (s) { return '<option value="' + s + '">' + esc(OB.posts.styles[s]) + '</option>'; }).join('');
    visible('postVideoGroup', video);
    $('postVideo').required = video && !editing;
    $('postContentLabel').textContent = video ? 'Mô tả ngắn' : 'Đoạn lật thử';
    $('postContent').placeholder = video ? 'Video nói về điều gì, vì sao nên đọc cuốn này?' : 'Một tình huống kịch tính, một nút thắt nhỏ hoặc vài dòng tóm tắt khiến người đọc muốn biết tiếp...';
    if (!video) { clearVideo(); }
  }

  function count() { $('postContentCount').textContent = $('postContent').value.length + '/600'; }

  function clearVideo() {
    if (preview) { URL.revokeObjectURL(preview); preview = null; }
    $('postVideo').value = '';
    $('postVideoPreview').removeAttribute('src');
    visible('postVideoPreview', false);
  }

  function resetForm() {
    editing = null;
    form.reset();
    clearVideo();
    form.querySelectorAll('[name=loai]').forEach(function (r) { r.disabled = false; });
    $('postFormTitle').textContent = 'Đăng bài mới';
    $('postSubmit').textContent = 'Gửi duyệt';
    visible('postCancel', false);
    error('postError', '');
    syncType();
    count();
  }

  function edit(p) {
    resetForm();
    editing = p;
    form.elements.loai.value = p.loai;
    form.querySelectorAll('[name=loai]').forEach(function (r) { r.disabled = true; });
    syncType();
    $('postStyle').value = p.kieu;
    $('postBook').value = String(p.maSach);
    $('postTitle').value = p.tieuDe;
    $('postContent').value = p.noiDung;
    var url = p.loai === 'VIDEO' && OB.posts.videoUrl(p.videoUrl);
    if (url) { $('postVideoPreview').src = url; visible('postVideoPreview', true); }
    $('postFormTitle').textContent = 'Sửa bài';
    $('postSubmit').textContent = 'Lưu và gửi duyệt lại';
    visible('postCancel', true);
    count();
    form.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  function row(p) {
    var status = STATUS[p.trangThaiDuyet] || [p.trangThaiDuyet, 'secondary'];
    return '<article class="border rounded p-3 mb-3"><div class="d-flex flex-wrap justify-content-between gap-2"><div class="d-flex align-items-center gap-2"><i class="bi ' +
      (p.loai === 'VIDEO' ? 'bi-camera-video' : 'bi-journal-text') + '" aria-hidden="true"></i>' + OB.posts.tag(p) + '<span class="badge text-bg-' + status[1] + '">' + esc(status[0]) + '</span></div>' +
      '<span class="small text-muted">' + esc(OB.posts.ago(p.ngayTao)) + '</span></div>' +
      '<div class="fw-semibold text-break mt-2">' + esc(p.tieuDe) + '</div><div class="small text-muted text-break">Sách: ' + esc(p.tenSach) + '</div>' +
      '<p class="small text-break mt-2 mb-2" style="white-space:pre-wrap">' + esc(p.noiDung) + '</p>' +
      (p.lyDoTuChoi ? '<div class="small text-danger mb-2">Lý do: ' + esc(p.lyDoTuChoi) + '</div>' : '') +
      '<div class="d-flex flex-wrap align-items-center gap-2"><span class="small text-muted me-auto"><i class="bi bi-heart me-1" aria-hidden="true"></i>' + Number(p.soTim) + ' tim · <i class="bi bi-chat me-1" aria-hidden="true"></i>' + Number(p.soBinhLuan) + ' bình luận</span>' +
      (p.trangThaiDuyet === 'DA_DUYET' ? '<a class="btn btn-outline-secondary btn-sm" href="' + (p.loai === 'VIDEO' ? '/videos' : '/lat-thu-sach') + '?bai=' + Number(p.maBaiDang) + '">Xem bài</a>' : '') +
      '<button type="button" class="btn btn-outline-secondary btn-sm" data-edit="' + Number(p.maBaiDang) + '">Sửa</button>' +
      '<button type="button" class="btn btn-outline-danger btn-sm" data-delete="' + Number(p.maBaiDang) + '">Xóa</button></div></article>';
  }

  function loadPosts() {
    return OB.request('GET', BASE + '?page=' + page + '&size=10').then(function (data) {
      if (page > 0 && !data.content.length) { page--; return loadPosts(); }
      posts = data.content;
      error('postsError', '');
      $('postList').innerHTML = posts.map(row).join('') || '<p class="text-muted text-center py-4 mb-0">Bạn chưa đăng bài nào.</p>';
      visible('postsPagination', data.totalPages > 1);
      $('postsPageLabel').textContent = 'Trang ' + (page + 1) + ' / ' + data.totalPages;
      $('postsPrevious').disabled = page === 0;
      $('postsNext').disabled = page + 1 >= data.totalPages;
    }).catch(function (err) { failed(err, 'postsError'); });
  }

  function loadBooks(bookPage, found) {
    return OB.request('GET', '/api/store/me/books?trangThaiDuyet=DA_DUYET&size=100&sort=tenSach,asc&page=' + bookPage).then(function (data) {
      found = found.concat(data.content.filter(function (b) { return b.trangThaiBan === 'DANG_BAN'; }));
      if (bookPage + 1 < data.totalPages) { return loadBooks(bookPage + 1, found); }
      $('postBook').innerHTML = '<option value="">Chọn sách</option>' + found.map(function (b) {
        return '<option value="' + Number(b.maSach) + '">' + esc(b.tenSach) + '</option>';
      }).join('');
      if (!found.length) { error('postError', 'Cửa hàng chưa có sách nào đã duyệt và đang bán, nên chưa đăng bài được.'); }
      $('postSubmit').disabled = !found.length;
    }).catch(function (err) { failed(err, 'postError'); });
  }

  function lock(on) {
    busy = on;
    $('postFields').disabled = on;
    $('postSubmit').disabled = on;
    $('postCancel').disabled = on;
  }

  form.addEventListener('submit', function (event) {
    event.preventDefault();
    if (busy || !form.reportValidity()) { return; }
    var file = type() === 'VIDEO' ? $('postVideo').files[0] : null;
    if (file && !/\.(mp4|webm)$/i.test(file.name)) { error('postError', 'Vui lòng chọn video MP4 hoặc WebM.'); return; }
    if (file && file.size > MAX_VIDEO) { error('postError', 'Video không được vượt quá 50 MB.'); return; }
    var data = new window.FormData();
    data.append('maSach', $('postBook').value);
    data.append('kieu', $('postStyle').value);
    data.append('tieuDe', $('postTitle').value.trim());
    data.append('noiDung', $('postContent').value.trim());
    if (file) { data.append('video', file); }
    var url = editing ? BASE + '/' + editing.maBaiDang : BASE;
    error('postError', '');
    lock(true);
    visible('postUploading', !!file);
    OB.request('POST', url, data).then(function () {
      OB.toast('Đã gửi bài. Bài sẽ hiển thị sau khi quản lý duyệt.', 'success');
      resetForm();
      page = 0;
      return loadPosts();
    }).catch(function (err) { failed(err, 'postError'); }).then(function () { lock(false); visible('postUploading', false); });
  });

  $('postList').addEventListener('click', function (event) {
    var btn = event.target.closest('[data-edit], [data-delete]');
    if (!btn || busy) { return; }
    var id = Number(btn.getAttribute('data-edit') || btn.getAttribute('data-delete'));
    if (btn.hasAttribute('data-edit')) { edit(posts.filter(function (p) { return p.maBaiDang === id; })[0]); return; }
    OB.confirm('Tim và bình luận của bài cũng bị xóa. Không thể hoàn tác.', { title: 'Xóa bài đăng?', confirmText: 'Xóa bài' }).then(function (ok) {
      if (!ok) { return; }
      lock(true);
      OB.request('DELETE', BASE + '/' + id).then(function () {
        OB.toast('Đã xóa bài.', 'success');
        if (editing && editing.maBaiDang === id) { resetForm(); }
        return loadPosts();
      }).catch(function (err) { failed(err, 'postsError'); }).then(function () { lock(false); });
    });
  });

  form.querySelectorAll('[name=loai]').forEach(function (r) { r.addEventListener('change', syncType); });
  $('postContent').addEventListener('input', count);
  $('postCancel').addEventListener('click', resetForm);
  $('postVideo').addEventListener('change', function () {
    var file = this.files[0];
    if (preview) { URL.revokeObjectURL(preview); preview = null; }
    if (file) { preview = URL.createObjectURL(file); $('postVideoPreview').src = preview; }
    visible('postVideoPreview', !!file);
  });
  $('postsPrevious').addEventListener('click', function () { page--; loadPosts(); });
  $('postsNext').addEventListener('click', function () { page++; loadPosts(); });

  if (!OB.auth.isLoggedIn()) { return; }
  if (!OB.auth.hasRole(ROLE)) { visible('postsDenied', true); return; }
  visible('postsContent', true);
  resetForm();
  loadBooks(0, []);
  loadPosts();
  if (OB.notifications) {
    OB.notifications.refreshOn(['BAI_DANG_DUOC_DUYET', 'BAI_DANG_BI_TU_CHOI'], loadPosts, function () { return !busy; });
  }
})();
