// Tài khoản nhận tiền ở trang /store/books. Để riêng khỏi store.js
// vì đổi cái này không cần duyệt lại.
(function () {
  'use strict';

  var OB = window.BookLoop;
  var row = document.getElementById('storeBankRow');
  if (!OB || !row) { return; }

  var Auth = OB.auth;
  var Banks = window.BookLoopBanks;
  var store = null;
  var form = null;
  var saving = false;

  function $(id) { return document.getElementById(id); }
  function modal() { return window.bootstrap.Modal.getOrCreateInstance($('storeBankModal')); }

  function error(message) {
    $('storeBankError').textContent = message || '';
    $('storeBankError').classList.toggle('d-none', !message);
  }

  function render() {
    if (!store) {
      row.classList.add('d-none');
      return;
    }
    var has = !!store.soTaiKhoan;
    $('storeBankLine').textContent = has
      ? 'Nhận tiền: ' + Banks.name(store.maNganHang) + ' · ' + store.soTaiKhoan + ' · ' + (store.tenChuTaiKhoan || '')
      : 'Chưa khai tài khoản nhận tiền. Sàn chưa chi được tiền các đơn khách chuyển khoản trước.';
    $('editStoreBank').textContent = has ? 'Đổi tài khoản nhận tiền' : 'Khai tài khoản nhận tiền';
    row.classList.remove('d-none');
  }

  function open() {
    if (!store) { return; }
    error('');
    form.setValues(store);
    modal().show();
  }

  function save(event) {
    event.preventDefault();
    if (saving) { return; }

    var invalid = form.validate();
    if (invalid) {
      error(invalid);
      return;
    }
    var body = form.getValues();

    saving = true;
    $('storeBankSubmit').disabled = true;
    OB.request('PUT', '/api/store/me/bank-account', body).then(function (data) {
      store = data;
      render();
      modal().hide();
      OB.toast('Đã lưu tài khoản nhận tiền', 'success');
    }, function (err) {
      error(err.message);
    }).then(function () {
      saving = false;
      $('storeBankSubmit').disabled = false;
    });
  }

  if (!Auth.isLoggedIn()) { return; }

  form = OB.bankForm.create($('storeBankFormBox'), { idPrefix: 'storeBank' });
  $('editStoreBank').addEventListener('click', open);
  $('storeBankForm').addEventListener('submit', save);

  // Chưa có cửa hàng thì cứ ẩn, phần còn lại store.js lo
  OB.request('GET', '/api/store/me').then(function (data) {
    store = data;
    render();
  }, function () { });
})();
