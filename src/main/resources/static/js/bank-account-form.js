/*
 * Form nhập tài khoản ngân hàng, dùng ở hoàn tiền, cửa hàng và hộp thoại hủy đơn. Cả ba ô đều phải điền.
 *
 *   var form = BookLoop.bankForm.create(container, { idPrefix: 'refund' });
 *   form.setValues({ maNganHang, soTaiKhoan, tenChuTaiKhoan });
 *   form.getValues();   // giá trị đã chuẩn hóa
 *   form.validate();    // câu báo lỗi, '' là ổn
 */
(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || OB.bankForm) { return; }

  var Banks = window.BookLoopBanks;
  var ACCOUNT_PATTERN = /^[0-9A-Za-z]{4,30}$/;

  // Viết hoa, không dấu như trên thẻ
  function normalizeName(value) {
    return String(value || '')
      .normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D')
      .toUpperCase().replace(/\s+/g, ' ').trim();
  }

  function blank(value) { return value === null || value === undefined || String(value).trim() === ''; }

  // Trả về câu báo lỗi, '' là ổn
  function validate(values) {
    if (blank(values.maNganHang)) { return 'Bạn chưa chọn ngân hàng.'; }
    if (blank(values.soTaiKhoan)) { return 'Bạn chưa nhập số tài khoản.'; }
    if (!ACCOUNT_PATTERN.test(String(values.soTaiKhoan).trim())) {
      return 'Số tài khoản chỉ gồm chữ và số, từ 4 đến 30 ký tự.';
    }
    if (blank(values.tenChuTaiKhoan)) { return 'Bạn chưa nhập tên chủ tài khoản.'; }
    return '';
  }

  function create(root, options) {
    options = options || {};
    var p = options.idPrefix || 'bank';

    root.innerHTML =
      '<div class="mb-3"><label for="' + p + 'Bank" class="form-label">Ngân hàng</label><select id="' + p + 'Bank" class="form-select"></select></div>'
      + '<div class="mb-3"><label for="' + p + 'Account" class="form-label">Số tài khoản</label>'
      + '<input id="' + p + 'Account" class="form-control" maxlength="30" inputmode="numeric" autocomplete="off"></div>'
      + '<div class="mb-2"><label for="' + p + 'Owner" class="form-label">Tên chủ tài khoản</label>'
      + '<input id="' + p + 'Owner" class="form-control" maxlength="255" autocomplete="off" style="text-transform:uppercase"'
      + ' placeholder="Viết in hoa, không dấu, ví dụ NGUYEN VAN A"></div>';

    function $(suffix) { return root.querySelector('#' + p + suffix); }

    $('Owner').addEventListener('blur', function () { $('Owner').value = normalizeName($('Owner').value); });

    var api = {
      getValues: function () {
        var account = $('Account').value.trim();
        var owner = normalizeName($('Owner').value);
        return {
          maNganHang: $('Bank').value || null,
          soTaiKhoan: account || null,
          tenChuTaiKhoan: owner || null
        };
      },
      setValues: function (values) {
        values = values || {};
        Banks.fill($('Bank'), values.maNganHang || '');
        $('Account').value = values.soTaiKhoan || '';
        $('Owner').value = values.tenChuTaiKhoan || '';
      },
      validate: function () { return validate(api.getValues()); },
      isEmpty: function () {
        var v = api.getValues();
        return blank(v.maNganHang) && blank(v.soTaiKhoan) && blank(v.tenChuTaiKhoan);
      },
      // Để lại cho mấy trang đang gọi, giờ không còn tải ảnh nên luôn là false
      isUploading: function () { return false; },
      focus: function () { $('Bank').focus(); }
    };
    api.setValues({});
    return api;
  }

  OB.bankForm = { create: create, validate: validate, normalizeName: normalizeName };
})();
