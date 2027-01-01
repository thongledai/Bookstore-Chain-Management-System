(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB) { return; }

  var PURPOSES = [['GIAI_TRI', 'Giải trí, thư giãn'], ['HOC_TAP', 'Học tập, thi cử'], ['PHAT_TRIEN', 'Phát triển bản thân'],
    ['CONG_VIEC', 'Phục vụ công việc'], ['QUA_TANG', 'Làm quà tặng']];
  var LEVELS = [['CO_BAN', 'Dễ đọc, cho người mới'], ['TRUNG_BINH', 'Cần quen chủ đề một chút'], ['CHUYEN_SAU', 'Chuyên sâu']];

  function name(list, code) {
    var found = list.filter(function (x) { return x[0] === code; })[0];
    return found ? found[1] : code;
  }

  function selected(box) {
    return Array.prototype.map.call(box.querySelectorAll('[data-label-purpose]:checked'), function (x) { return x.value; });
  }

  function sync(box) {
    var names = selected(box).map(function (code) { return name(PURPOSES, code); });
    box.querySelector('[data-label-purpose-text]').textContent = names.join('; ') || 'Chọn mục đích đọc';
  }

  function draw(box, index) {
    var id = 'bookLabel' + index;
    box.innerHTML = '<div class="border rounded p-3"><div class="fw-semibold mb-2">Nhãn để khách tìm sách theo nhu cầu</div><div class="row g-3">' +
      '<div class="col-12"><span class="form-label d-inline-block" id="' + id + 'PurposeLabel">Phù hợp để <span class="text-danger">*</span></span><div class="dropdown">' +
      '<button type="button" class="form-control d-flex align-items-center justify-content-between gap-2 text-start" id="' + id + 'Purpose" data-bs-toggle="dropdown" data-bs-auto-close="outside" aria-expanded="false" aria-labelledby="' + id + 'PurposeLabel ' + id + 'PurposeText">' +
      '<span class="text-truncate" id="' + id + 'PurposeText" data-label-purpose-text></span><i class="bi bi-chevron-down" aria-hidden="true"></i></button>' +
      '<div class="dropdown-menu w-100 p-2" role="group" aria-labelledby="' + id + 'PurposeLabel">' +
      PURPOSES.map(function (p) {
        return '<label class="dropdown-item d-flex align-items-center gap-2 rounded"><input class="form-check-input m-0" type="checkbox" value="' + p[0] + '" data-label-purpose><span>' + p[1] + '</span></label>';
      }).join('') + '</div></div><div class="form-text">Chọn được nhiều mục.</div></div>' +
      '<div class="col-sm-7"><label class="form-label" for="' + id + 'Level">Độ khó <span class="text-danger">*</span></label>' +
      '<select class="form-select" id="' + id + 'Level" data-label-level required><option value="">Chọn độ khó</option>' +
      LEVELS.map(function (l) { return '<option value="' + l[0] + '">' + l[1] + '</option>'; }).join('') + '</select></div>' +
      '<div class="col-sm-5"><label class="form-label" for="' + id + 'Pages">Số trang <span class="text-danger">*</span></label>' +
      '<input type="number" class="form-control" id="' + id + 'Pages" min="1" max="10000" step="1" data-label-pages required></div></div></div>';
    sync(box);
    box.addEventListener('change', function () { sync(box); });
    var form = box.closest('form');
    if (form) { form.addEventListener('reset', function () { setTimeout(function () { sync(box); }, 0); }); }
  }

  OB.bookLabels = {
    read: function (box) {
      var purposes = selected(box);
      return purposes.length ? { mucDich: purposes, trinhDo: box.querySelector('[data-label-level]').value,
        soTrang: Number(box.querySelector('[data-label-pages]').value) } : null;
    },
    fill: function (box, title) {
      var purposes = (title && title.mucDich) || [];
      box.querySelectorAll('[data-label-purpose]').forEach(function (x) { x.checked = purposes.indexOf(x.value) >= 0; });
      box.querySelector('[data-label-level]').value = (title && title.trinhDo) || '';
      box.querySelector('[data-label-pages]').value = (title && title.soTrang) || '';
      sync(box);
    },
    complete: function (title) { return !!(title.mucDich && title.mucDich.length && title.trinhDo && title.soTrang); },
    summary: function (title) {
      return (title.mucDich || []).map(function (p) { return name(PURPOSES, p); })
        .concat(title.trinhDo ? [name(LEVELS, title.trinhDo)] : [], title.soTrang ? [title.soTrang + ' trang'] : []).join(' · ');
    }
  };

  document.querySelectorAll('[data-book-labels]').forEach(draw);
})();
