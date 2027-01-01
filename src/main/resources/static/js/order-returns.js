/* Trả hàng sau khi nhận: khối thông tin dùng chung cho khách và cửa hàng, cộng hộp thoại gửi yêu cầu của khách. */
(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || OB.returns) { return; }

  var esc = OB.escapeHtml;
  var MAX_IMAGES = 5;
  var MAX_IMAGE = 10 * 1024 * 1024;
  var modalEl = null;
  var context = null;   // { mode: 'request' | 'escalate', id, onDone }
  var busy = false;

  function date(v) { return v ? new Date(v).toLocaleString('vi-VN') : ''; }
  function line(label, value) { return value ? '<div class="text-break"><strong>' + label + ':</strong> ' + esc(value) + '</div>' : ''; }

  function images(urls) {
    return (urls || []).filter(function (u) { return /^https:\/\//i.test(u); }).map(function (u) {
      return '<a href="' + esc(u) + '" target="_blank" rel="noopener noreferrer"><img src="' + esc(u) + '" class="img-thumbnail" ' +
        'style="width:64px;height:64px;object-fit:cover" alt="Ảnh minh chứng" referrerpolicy="no-referrer"></a>';
    }).join('');
  }

  /* Thông tin yêu cầu trả hàng của một đơn con. */
  function box(st, storeView) {
    var y = st.yeuCauTra;
    if (!y) { return ''; }
    var ended = y.trangThai === 'TU_CHOI' || y.trangThai === 'CUA_HANG_TU_CHOI';
    var hint = '';
    if (y.trangThai === 'CHAP_NHAN') {
      hint = storeView ? 'Khi nhận lại sách, hãy bấm "Đã nhận lại sách" để hoàn tiền cho khách.'
        : 'Hãy gửi sách về cửa hàng. Tiền được hoàn (không gồm phí vận chuyển) sau khi cửa hàng nhận lại sách.';
    } else if (y.trangThai === 'HOAN_TAT' && !storeView) {
      hint = 'Xem và nhập tài khoản nhận tiền tại mục Hoàn tiền của tôi.';
    }
    return '<div class="' + (ended ? 'order-ship-warn' : 'order-ship-info') + '"><div><i class="bi bi-arrow-return-left me-1" aria-hidden="true"></i><strong>Trả hàng: ' +
      esc(y.tenTrangThai) + '</strong> <span class="small">(' + esc(date(y.ngayCapNhat)) + ')</span></div>' +
      line('Lý do', y.lyDo) + line('Cửa hàng phản hồi', y.phanHoiCuaHang) + line('Khiếu nại', y.noiDungKhieuNai) + line('Sàn phản hồi', y.phanHoiQuanLy) +
      (hint ? '<div>' + esc(hint) + '</div>' : '') + '<div class="d-flex flex-wrap gap-2 mt-1">' + images(y.hinhAnhUrls) + '</div></div>';
  }

  /* Nút của khách. */
  function customerButtons(st) {
    if (st.coTheTraHang) {
      return '<button type="button" class="btn-order-cancel" data-return="request"' + (st.tuiMu ? ' data-bag' : '') + ' data-id="' + esc(st.maDHCH) + '" title="Hạn trả hàng: ' + esc(date(st.hanTraHang)) + '">' + (st.tuiMu ? 'Khiếu nại' : 'Trả hàng') + '</button>';
    }
    if (st.yeuCauTra && st.yeuCauTra.duocKhieuNai) {
      return '<button type="button" class="btn-order-cancel" data-return="escalate" data-id="' + esc(st.maDHCH) + '">Khiếu nại lên sàn</button>';
    }
    return '';
  }

  function find(selector) { return modalEl.querySelector(selector); }
  function showError(message) {
    find('[data-error]').textContent = message || '';
    find('[data-error]').classList.toggle('d-none', !message);
  }

  function ensureModal() {
    if (modalEl) { return; }
    modalEl = document.createElement('div');
    modalEl.className = 'modal fade';
    modalEl.tabIndex = -1;
    modalEl.setAttribute('aria-labelledby', 'returnModalTitle');
    modalEl.setAttribute('aria-hidden', 'true');
    modalEl.innerHTML = '<div class="modal-dialog modal-dialog-centered"><div class="modal-content"><form novalidate>' +
      '<div class="modal-header"><h2 class="modal-title fs-5" id="returnModalTitle"></h2><button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button></div>' +
      '<div class="modal-body"><p class="small text-muted" data-hint></p><div class="alert alert-danger d-none" role="alert" data-error></div>' +
      '<div class="mb-3" data-issue><label class="form-label fw-semibold" for="returnIssue">Túi gặp vấn đề gì?</label><select class="form-select" id="returnIssue"><option value="">Chọn vấn đề</option>' +
      '<option value="SACH_LOI">Sách bị lỗi</option><option value="THIEU_SACH">Thiếu sách</option><option value="DUOI_CAM_KET">Tổng giá trị dưới mức cam kết</option></select></div>' +
      '<label class="form-label fw-semibold" for="returnReason" data-label></label><textarea class="form-control" id="returnReason" rows="4" maxlength="1000"></textarea>' +
      '<div class="mt-3" data-files><label class="form-label fw-semibold" for="returnImages">Ảnh sách đã nhận <span class="fw-normal text-muted">(nên có, tối đa 5 ảnh)</span></label>' +
      '<input type="file" class="form-control" id="returnImages" multiple accept="image/jpeg,image/png,image/webp"></div></div>' +
      '<div class="modal-footer"><button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Đóng</button><button type="submit" class="btn btn-accent">Gửi</button></div>' +
      '</form></div></div>';
    document.body.appendChild(modalEl);
    find('form').addEventListener('submit', submit);
  }

  function open(mode, id, onDone, bag) {
    ensureModal();
    context = { mode: mode, id: id, onDone: onDone, bag: bag };
    var request = mode === 'request';
    find('#returnModalTitle').textContent = (bag ? 'Khiếu nại túi mù #' : request ? 'Trả hàng đơn #' : 'Khiếu nại đơn #') + id;
    find('[data-hint]').textContent = bag
      ? 'Cửa hàng sẽ xem và phản hồi. Nếu được chấp nhận, bạn gửi sách về cửa hàng và được hoàn tiền túi, không gồm phí vận chuyển.'
      : request
      ? 'Cửa hàng sẽ xem và phản hồi. Nếu được chấp nhận, bạn gửi sách về cửa hàng và được hoàn tiền sách, không gồm phí vận chuyển.'
      : 'Sàn sẽ xem yêu cầu, phản hồi của cửa hàng và ảnh bạn đã gửi để phân xử.';
    find('[data-label]').textContent = bag ? 'Mô tả vấn đề' : request ? 'Lý do trả hàng' : 'Nội dung khiếu nại';
    find('[data-files]').classList.toggle('d-none', !request);
    find('[data-issue]').classList.toggle('d-none', !bag);
    find('form').reset();
    showError('');
    window.bootstrap.Modal.getOrCreateInstance(modalEl).show();
  }

  function upload(files) {
    return files.reduce(function (chain, file) {
      return chain.then(function (urls) {
        var data = new window.FormData();
        data.append('file', file);
        return OB.request('POST', '/api/orders/returns/images', data).then(function (r) { return urls.concat(r.url); });
      });
    }, Promise.resolve([]));
  }

  function submit(event) {
    event.preventDefault();
    if (busy || !context) { return; }
    var current = context;
    var request = current.mode === 'request';
    var min = request ? 20 : 10;
    var issue = current.bag ? find('#returnIssue').value : null;
    if (current.bag && !issue) { showError('Hãy chọn vấn đề của túi.'); return; }
    var reason = find('#returnReason').value.trim();
    if (reason.length < min) { showError('Vui lòng nhập ít nhất ' + min + ' ký tự.'); return; }
    var files = request ? Array.prototype.slice.call(find('#returnImages').files) : [];
    if (files.length > MAX_IMAGES) { showError('Tối đa ' + MAX_IMAGES + ' ảnh.'); return; }
    if (files.some(function (f) { return ['image/jpeg', 'image/png', 'image/webp'].indexOf(f.type) === -1 || f.size > MAX_IMAGE; })) {
      showError('Chỉ nhận ảnh JPEG, PNG hoặc WebP, mỗi ảnh tối đa 10 MB.');
      return;
    }

    busy = true;
    showError('');
    find('[type="submit"]').disabled = true;
    upload(files).then(function (urls) {
      var url = '/api/orders/store-orders/' + current.id + '/return';
      return request ? OB.request('POST', url, { lyDo: reason, hinhAnhUrls: urls, loaiLoi: issue })
        : OB.request('POST', url + '/escalate', { noiDung: reason });
    }).then(function () {
      window.bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      OB.toast(request && !current.bag ? 'Đã gửi yêu cầu trả hàng.' : 'Đã gửi khiếu nại.', 'success');
      current.onDone();
    }).catch(function (err) {
      if (OB.auth.handleAuthError(err, OB.ROLE_CUSTOMER)) { return; }
      showError(err.message);
    }).then(function () { busy = false; find('[type="submit"]').disabled = false; });
  }

  function bindCustomer(container, onDone) {
    container.addEventListener('click', function (event) {
      var button = event.target.closest('button[data-return]');
      if (button) { open(button.getAttribute('data-return'), Number(button.getAttribute('data-id')), onDone, button.hasAttribute('data-bag')); }
    });
  }

  OB.returns = { box: box, customerButtons: customerButtons, bindCustomer: bindCustomer };
})();
