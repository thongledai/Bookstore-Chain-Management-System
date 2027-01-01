(function () {
  'use strict';

  var OB = window.BookLoop;
  var form = document.getElementById('needForm');
  if (!OB || !OB.bookCards || !form) { return; }

  var params = new URLSearchParams(window.location.search);
  if (window.location.pathname !== '/' || params.get('q') || params.get('category')) { return; }

  var LAST_STEP = 3;
  var PAGES_PER_HOUR = { CO_BAN: 40, TRUNG_BINH: 30, CHUYEN_SAU: 20 };
  var DAYS = { CUOI_TUAN: 2, MOT_TUAN: 7, HAI_TUAN: 14, MOT_THANG: 30 };
  var MINUTES = { 15: '15 phút', 30: '30 phút', 60: '1 tiếng', 120: '2 tiếng' };
  var DEADLINES = { CUOI_TUAN: 'cuối tuần này', MOT_TUAN: 'một tuần', HAI_TUAN: 'hai tuần', MOT_THANG: 'một tháng' };
  var PURPOSES = { GIAI_TRI: 'để giải trí', HOC_TAP: 'để học, ôn thi', PHAT_TRIEN: 'để hiểu mình hơn', CONG_VIEC: 'để làm việc giỏi hơn', QUA_TANG: 'để làm quà' };
  var LEVELS = { CO_BAN: 'đọc nhẹ nhàng', TRUNG_BINH: 'có chút thử thách', CHUYEN_SAU: 'đọc thật sâu' };

  var esc = OB.escapeHtml;
  var answers = {};
  var step = 0;
  var sequence = 0;

  function $(id) { return document.getElementById(id); }
  function show(id, on) { $(id).classList.toggle('d-none', !on); }
  function money(thousands) { return Math.round(thousands * 1000).toLocaleString('vi-VN') + ' đ'; }

  function select(tab) {
    var needs = tab === 'nhu-cau';
    show('homeExplore', !needs);
    show('homeNeeds', needs);
  }

  function price(id) {
    var value = $(id).value.trim();
    return value === '' ? null : Number(value);
  }

  function priceError() {
    var from = price('needPriceFrom');
    var to = price('needPriceTo');
    if (!$('needPriceFrom').validity.valid || !$('needPriceTo').validity.valid) { return 'Giá bạn nhập chưa đúng, thử lại giúp mình nhé.'; }
    return from !== null && to !== null && from > to ? 'Giá "từ" đang lớn hơn giá "đến".' : '';
  }

  function pricePhrase() {
    var from = price('needPriceFrom');
    var to = price('needPriceTo');
    if (from === null && to === null) { return ''; }
    if (from === null) { return 'dưới ' + money(to); }
    if (to === null) { return 'trên ' + money(from); }
    return 'giá từ ' + money(from) + ' đến ' + money(to);
  }

  function timePhrase() {
    return answers.thoiGian ? 'mỗi ngày đọc ' + MINUTES[answers.phutMoiNgay] + ', xong trong ' + DEADLINES[answers.thoiGian] : '';
  }

  function drawRecap() {
    var parts = [PURPOSES[answers.mucDich], LEVELS[answers.trinhDo], timePhrase(), priceError() ? '' : pricePhrase()]
      .map(function (text, index) { return text ? '<button type="button" data-go="' + index + '">' + esc(text) + '</button>' : ''; })
      .filter(Boolean);
    $('needRecap').innerHTML = parts.length ? 'Bạn đang tìm một cuốn ' + parts.join(', ') + '.' : 'Kể mình nghe một chút, mình tìm sách cho.';
  }

  function drawHint() {
    var hint = '';
    if (answers.thoiGian) {
      var hours = answers.phutMoiNgay * DAYS[answers.thoiGian] / 60;
      var pages = Math.floor(hours * (PAGES_PER_HOUR[answers.trinhDo] || 30) / 10) * 10;
      hint = 'Vậy là bạn có khoảng ' + hours.toLocaleString('vi-VN', { maximumFractionDigits: 1 }) + ' tiếng, ' +
        (pages < 80 ? 'hơi ít cho một cuốn trọn vẹn. Thử thêm chút thời gian nhé?' : 'vừa cho một cuốn chừng ' + pages + ' trang.');
    } else if (answers.thoiGian === '') {
      hint = 'Cứ thong thả, mình sẽ không loại những cuốn dày.';
    }
    $('needTimeHint').textContent = hint;
  }

  function drawPrice() {
    var current = $('needPriceFrom').value.trim() + ',' + $('needPriceTo').value.trim();
    form.querySelectorAll('[data-price]').forEach(function (b) {
      var preset = b.getAttribute('data-price');
      b.setAttribute('aria-pressed', String(preset === current && (current !== ',' || answers.giaTuyY === true)));
    });
    $('needPriceError').textContent = priceError();
    show('needPriceError', !!priceError());
  }

  function draw() {
    form.querySelectorAll('[data-key]').forEach(function (b) {
      var value = answers[b.getAttribute('data-key')];
      b.setAttribute('aria-pressed', String(value !== undefined && String(value) === b.getAttribute('data-value')));
    });
    form.querySelectorAll('[data-step]').forEach(function (s) { s.classList.toggle('d-none', Number(s.getAttribute('data-step')) !== step); });
    show('needBack', step > 0);
    show('needNext', step === 2 || (step < LAST_STEP && answers[step === 0 ? 'mucDich' : 'trinhDo'] !== undefined));
    $('needNext').disabled = step === 2 && answers.thoiGian === undefined;
    show('needSubmit', step === LAST_STEP);
    drawRecap();
    drawHint();
    drawPrice();
  }

  function go(next) {
    step = Math.max(0, Math.min(LAST_STEP, next));
    draw();
    form.querySelector('[data-step="' + step + '"] h2').focus();
  }

  function sentence(list) {
    return list.map(function (text, index) { return index ? text.charAt(0).toLowerCase() + text.slice(1) : text; }).join(', ') + '.';
  }

  function verdict(score) {
    return score >= 85 ? 'Rất hợp với bạn' : score >= 70 ? 'Khá hợp với bạn' : 'Đáng xem thử';
  }

  function result(item) {
    return '<div class="col-6 col-md-4 col-lg-3 need-result"><div class="need-verdict">' + verdict(item.doHop) + '<small>' + Number(item.doHop) + '%</small></div>' +
      OB.bookCards.render(item.sach, { columns: 'need-card' }) +
      '<p class="need-why">' + esc((item.hop.length ? sentence(item.hop) : '') + (item.thoiGianDoc ? ' ' + item.thoiGianDoc + '.' : '')) + '</p>' +
      (item.chuaHop.length ? '<p class="need-why">Chỉ là: ' + esc(sentence([''].concat(item.chuaHop)).replace(/^, /, '')) + '</p>' : '') + '</div>';
  }

  function state(text) { $('needState').textContent = text; show('needState', !!text); }

  function search() {
    var from = price('needPriceFrom');
    var to = price('needPriceTo');
    var query = new URLSearchParams();
    ['mucDich', 'trinhDo', 'phutMoiNgay', 'thoiGian'].forEach(function (key) { if (answers[key]) { query.set(key, answers[key]); } });
    if (from !== null) { query.set('giaTu', Math.round(from * 1000)); }
    if (to !== null) { query.set('giaDen', Math.round(to * 1000)); }

    var request = ++sequence;
    show('needOutcome', true);
    $('needResults').innerHTML = '';
    if (!answers.mucDich && !answers.trinhDo && !answers.thoiGian && from === null && to === null) {
      $('needOutcomeTitle').textContent = 'Mình cần thêm một gợi ý nhỏ';
      state('Bạn chọn giúp mình ít nhất một điều cụ thể ở trên nhé.');
      return;
    }
    $('needOutcomeTitle').textContent = 'Đợi mình lục kệ sách một chút...';
    state('');
    $('needSubmit').disabled = true;
    OB.request('GET', '/api/books/recommend?' + query.toString()).then(function (items) {
      if (request !== sequence) { return; }
      $('needOutcomeTitle').textContent = items.length ? (items.length === 1 ? 'Có một cuốn hợp với bạn' : 'Có ' + items.length + ' cuốn hợp với bạn') : 'Tiếc quá, chưa có cuốn nào thật hợp';
      state(items.length ? '' : 'Thử nới tầm giá hoặc thời gian đọc xem sao. Bạn bấm vào phần gạch chân ở trên để đổi nhanh.');
      $('needResults').innerHTML = items.map(result).join('');
      if (OB.wishlist) { OB.wishlist.refreshButtons(); }
      $('needOutcomeTitle').focus({ preventScroll: true });
      $('needOutcome').scrollIntoView({ behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth', block: 'start' });
    }).catch(function (err) {
      if (request !== sequence) { return; }
      $('needOutcomeTitle').textContent = 'Có trục trặc rồi';
      state(err.message);
    }).then(function () { if (request === sequence) { $('needSubmit').disabled = false; } });
  }

  form.addEventListener('click', function (event) {
    var jump = event.target.closest('[data-go]');
    if (jump) { go(Number(jump.getAttribute('data-go'))); return; }
    var preset = event.target.closest('[data-price]');
    if (preset) {
      var range = preset.getAttribute('data-price').split(',');
      $('needPriceFrom').value = range[0];
      $('needPriceTo').value = range[1];
      answers.giaTuyY = !range[0] && !range[1];
      draw();
      return;
    }
    var choice = event.target.closest('[data-key]');
    if (!choice) { return; }
    var key = choice.getAttribute('data-key');
    answers[key] = choice.getAttribute('data-value');
    if (key === 'thoiGian' && answers.thoiGian && !answers.phutMoiNgay) { answers.phutMoiNgay = '30'; }
    if (key === 'mucDich' || key === 'trinhDo') { go(step + 1); } else { draw(); }
  });
  ['needPriceFrom', 'needPriceTo'].forEach(function (id) {
    $(id).addEventListener('input', function () { answers.giaTuyY = false; drawPrice(); drawRecap(); });
  });
  $('needBack').addEventListener('click', function () { go(step - 1); });
  $('needNext').addEventListener('click', function () { go(step + 1); });
  form.addEventListener('submit', function (event) {
    event.preventDefault();
    if (step !== LAST_STEP || $('needSubmit').disabled || priceError()) { return; }
    search();
  });
  $('needRestart').addEventListener('click', function () {
    sequence++;
    answers = {};
    $('needPriceFrom').value = '';
    $('needPriceTo').value = '';
    $('needSubmit').disabled = false;
    show('needOutcome', false);
    go(0);
  });

  select(params.get('tab') || '');
  draw();
})();
