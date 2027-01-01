(function () {
  'use strict';

  var OB = window.BookLoop;
  var board = document.getElementById('bingoBoard');
  if (!OB || !board) { return; }

  var Auth = OB.auth;
  var esc = OB.escapeHtml;
  var LEVELS = { DE: ['Dễ', 'is-de'], VUA: ['Vừa', 'is-vua'], KHO: ['Khó', 'is-kho'] };
  var CARDS = {
    DOI: { ten: 'Đổi', lop: 'is-doi', icon: 'bi-arrow-repeat', moTa: 'Thay nhiệm vụ khác cùng cấp' },
    JOKER: { ten: 'Joker', lop: 'is-joker', icon: 'bi-stars', moTa: 'Xong ngay một ô, trừ ô khó' },
    TANG: { ten: 'Tặng', lop: 'is-tang', icon: 'bi-gift', moTa: 'Chuyển thẻ Đổi hoặc Joker' }
  };
  var SIZE = 5;
  var START = 12;
  var MOTIFS = [
    '<path d="M24 41V12M24 34c-7 0-11-4-11-10 7 0 11 4 11 10ZM24 34c7 0 11-4 11-10-7 0-11 4-11 10ZM24 22c-5 0-8-3-8-8 5 0 8 3 8 8ZM24 22c5 0 8-3 8-8-5 0-8 3-8 8Z"/><circle cx="24" cy="8" r="2.5"/>',
    '<path d="M30 9a16 16 0 1 0 8 24A13 13 0 0 1 30 9Z"/><path d="m36 11 1.3 3.7L41 16l-3.7 1.300L36 21l-1.3-3.700L31 16l3.7-1.300ZM29 22l.9 2.1 2.1.9-2.1.9L29 28l-.9-2.1-2.1-.9 2.1-.9Z"/>',
    '<path d="M24 16c-4-4-10-5-17-5v24c7 0 13 1 17 5 4-4 10-5 17-5V11c-7 0-13 1-17 5ZM24 16v24M12 18c3 .2 5.5.8 8 2M12 25c3 .2 5.5.8 8 2M36 18c-3 .2-5.5.8-8 2M36 25c-3 .2-5.5.8-8 2"/>',
    '<path d="m24 5 4.5 14.500L43 24l-14.5 4.500L24 43l-4.5-14.500L5 24l14.5-4.500ZM13 13l5 5M35 13l-5 5M13 35l5-5M35 35l-5-5"/><circle cx="24" cy="24" r="3"/>'
  ];
  var EVENTS = ['BINGO_HOAN_THANH', 'BINGO_CHON_O', 'BINGO_THUONG', 'BINGO_THU_HOI', 'BINGO_DOI_NHIEM_VU', 'BINGO_TANG_THE'];
  var state = null;
  var pick = null;
  var giftCard = null;
  var busy = false;
  var deadline = 0;
  var timer = null;
  var suggestId = 0;

  function $(id) { return document.getElementById(id); }
  function modal(id) { return window.bootstrap.Modal.getOrCreateInstance($(id)); }
  function show(id, visible) { $(id).classList.toggle('d-none', !visible); }
  function date(value) { return new Date(value).toLocaleDateString('vi-VN'); }

  function keepMoney(text) { return esc(text).replace(/ đ(?![a-zà-ỹ])/gi, '&nbsp;đ'); }

  function message(text, button) {
    $('bingoMessage').innerHTML = esc(text) + (button || '');
    show('bingoMessage', true);
    show('bingoGame', false);
    show('bingoClock', false);
  }

  function seen() {
    try { return JSON.parse(window.localStorage.getItem('bookloop-bingo-' + state.maBang)) || { mo: [], xong: [] }; }
    catch (e) { return { mo: [], xong: [] }; }
  }

  function remember() {
    var pluck = function (key) {
      return state.cacO.filter(function (c) { return c[key]; }).map(function (c) { return c.viTri; });
    };
    try {
      window.localStorage.setItem('bookloop-bingo-' + state.maBang,
        JSON.stringify({ mo: pluck('daMo'), xong: pluck('daXong') }));
    } catch (e) { return; }
  }

  function lineCells() {
    var cells = {};
    state.duongXong.forEach(function (line) {
      for (var i = 0; i < SIZE; i++) {
        var position = line < SIZE ? line * SIZE + i : line < SIZE * 2 ? i * SIZE + line - SIZE
          : line === SIZE * 2 ? i * (SIZE + 1) : (i + 1) * (SIZE - 1);
        cells[position] = true;
      }
    });
    return cells;
  }

  function coverHtml(position) {
    var row = Math.floor(position / SIZE);
    return '<i class="bingo-cover' + ((row + position) % 2 ? ' is-alt' : '') + '" aria-hidden="true"><svg viewBox="0 0 48 48">'
      + MOTIFS[(position + row * 2) % MOTIFS.length] + '</svg></i>';
  }

  function cellHtml(cell, before, lines) {
    var place = ' data-cell="' + cell.viTri + '"';
    if (!cell.daMo) {
      return '<button type="button" class="bingo-cell" disabled' + place + ' aria-label="Ô ' + (cell.viTri + 1)
        + ', chưa mở">' + coverHtml(cell.viTri) + '</button>';
    }
    var level = LEVELS[cell.cap];
    var fresh = before.mo.indexOf(cell.viTri) < 0;
    var classes = ['bingo-cell', level[1], cell.daXong ? 'is-done' : 'is-open'];
    if (fresh) { classes.push('is-reveal'); }
    if (fresh && cell.viTri === START) { classes.push('is-center'); }
    if (!fresh && cell.daXong && before.xong.indexOf(cell.viTri) < 0) {
      classes.push('is-new-done');
      if (cell.viTri === START) { classes.push('is-center'); }
    }
    if (lines[cell.viTri]) { classes.push('is-line'); }
    if (pick && pick.cells.indexOf(cell.viTri) >= 0) { classes.push('is-target'); }
    return '<button type="button" class="' + classes.join(' ') + '"' + place + ' aria-label="' + esc('Ô ' + (cell.viTri + 1) + ', '
      + level[0].toLowerCase() + ': ' + cell.tieuDe + (cell.daXong ? ', đã hoàn thành' : '')) + '">'
      + '<div class="bingo-face"><b>' + level[0] + (cell.daXong ? '<i class="bingo-check" aria-hidden="true">✓</i>' : '') + '</b>'
      + '<span class="bingo-long">' + esc(cell.tieuDe) + '</span><span class="bingo-short">' + esc(cell.nhanNgan) + '</span></div>'
      + (fresh ? coverHtml(cell.viTri) : '') + '</button>';
  }

  function renderBoard() {
    var before = seen();
    var lines = lineCells();
    board.classList.toggle('is-picking', !!pick);
    board.innerHTML = state.cacO.map(function (cell) { return cellHtml(cell, before, lines); }).join('');
    remember();
  }

  function renderBooks() {
    show('bingoBooksBox', state.sachCho.length > 0);
    $('bingoBooks').innerHTML = state.sachCho.map(function (book) {
      var count = book.oPhuHop.length;
      return '<li><div><strong>' + esc(book.tenSach) + '</strong><small>'
        + (count ? 'Khớp ' + count + ' ô đang mở' : 'Chưa khớp ô nào đang mở') + '</small></div>'
        + (count ? '<button type="button" class="btn btn-sm btn-accent" data-book="' + book.maSB + '">Chọn ô</button>' : '') + '</li>';
    }).join('');
  }

  function renderCards() {
    var done = state.cacO.filter(function (c) { return c.daXong; }).length;
    $('bingoCards').innerHTML = state.cacThe.map(function (card) {
      var type = CARDS[card.loai];
      return '<button type="button" class="bingo-card ' + type.lop + '" data-card="' + card.maThe + '">'
        + '<i class="bi ' + type.icon + '" aria-hidden="true"></i><span><strong>' + type.ten + '</strong><small>'
        + esc(card.nguoiTang ? 'Quà từ ' + card.nguoiTang : type.moTa) + '</small></span></button>';
    }).join('');
    $('bingoCardHint').textContent = done >= 24
      ? (state.cacThe.length ? '' : 'Bạn đã nhận đủ thẻ của mùa này.')
      : 'Còn ' + (3 - done % 3) + ' ô nữa là có thẻ mới.';
    $('bingoProgress').textContent = done + '/' + state.cacO.length + ' ô';
  }

  function rewardHtml(reward) {
    if (reward.trangThai === 'CHUA_MO') {
      return '<li><div><strong>' + keepMoney(reward.ten) + '</strong><small>Chưa mở</small></div>'
        + '<button type="button" class="btn btn-sm btn-accent" data-open="' + reward.maPT + '">Mở túi</button></li>';
    }
    var book = reward.maSach
      ? '<small>Sách trong túi: <a href="/books/' + reward.maSach + '">' + esc(reward.tenSach) + '</a></small><br>' : '';
    return '<li class="' + (reward.daDung ? 'is-used' : '') + '"><div><strong>' + keepMoney(reward.ten) + '</strong>' + book
      + (reward.daDung ? '<small>Đã dùng</small>'
        : '<button type="button" class="bingo-code" data-copy="' + esc(reward.maVoucher) + '" title="Sao chép mã">' + esc(reward.maVoucher) + '</button>'
          + ' <small>dùng đến ' + date(reward.hanDung) + '</small>') + '</div></li>';
  }

  function renderRewards() {
    $('bingoRewards').innerHTML = state.phanThuong.length ? state.phanThuong.map(rewardHtml).join('')
      : '<li><small>Hoàn thành một hàng ngang, hàng dọc hoặc đường chéo để nhận quà đầu tiên.</small></li>';
    $('bingoTiers').innerHTML = state.mucThuong.map(function (tier) {
      return '<dt>' + (tier.soOKho ? 'Có từ ' + tier.soOKho + ' ô khó' : 'Không có ô khó') + '</dt><dd>' + keepMoney(tier.ten) + '</dd>';
    }).join('');
  }

  function renderHistory() {
    $('bingoHistory').innerHTML = state.lichSu.length ? state.lichSu.map(function (log) {
      return '<li class="is-' + log.loai.toLowerCase() + '"><span>' + keepMoney(log.noiDung) + '</span><time>'
        + new Date(log.thoiGian).toLocaleString('vi-VN', { hour: '2-digit', minute: '2-digit', day: 'numeric', month: 'numeric' }) + '</time></li>';
    }).join('') : '<li class="is-empty">Chưa có gì. Hoàn thành ô đầu tiên, mọi bước sau đó sẽ được ghi lại ở đây.</li>';
  }

  function tick() {
    var left = Math.max(0, Math.round((deadline - Date.now()) / 1000));
    var two = function (n) { return String(n).padStart(2, '0'); };
    $('bingoTime').textContent = Math.floor(left / 86400) + ' ngày ' + two(Math.floor(left % 86400 / 3600)) + ':'
      + two(Math.floor(left % 3600 / 60)) + ':' + two(left % 60);
    if (!left) { window.clearInterval(timer); window.setTimeout(load, 2000); }
  }

  function startClock() {
    deadline = Date.now() + state.conLaiGiay * 1000;
    $('bingoSeason').textContent = state.tenMua + ' còn lại';
    show('bingoClock', true);
    window.clearInterval(timer);
    timer = window.setInterval(tick, 1000);
    tick();
  }

  function apply(data) {
    state = data;
    setPick(null, true);
    renderBoard();
    renderBooks();
    renderCards();
    renderRewards();
    renderHistory();
    startClock();
    show('bingoMessage', false);
    show('bingoGame', true);
  }

  function setPick(next, silent) {
    pick = next;
    show('bingoPick', !!pick);
    $('bingoPickText').textContent = pick ? pick.text : '';
    if (!silent) {
      renderBoard();
      if (pick) {
        board.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
        var first = board.querySelector('.is-target');
        if (first) { first.focus({ preventScroll: true }); }
      }
    }
  }

  function openCells(skipHard) {
    return state.cacO.filter(function (c) {
      return c.daMo && !c.daXong && !(skipHard && c.cap === 'KHO');
    }).map(function (c) { return c.viTri; });
  }

  function send(path, body, done) {
    if (busy) { return Promise.resolve(false); }
    busy = true;
    return OB.request('POST', '/api/bingo' + path, body).then(function (data) {
      busy = false;
      apply(data);
      OB.toast(done, 'success');
      return true;
    }, function (err) {
      busy = false;
      throw err;
    });
  }

  function fail(err) {
    if (Auth.handleAuthError && Auth.handleAuthError(err)) { return; }
    OB.toast(err.message, 'danger');
    load();
  }

  function chooseBook(id) {
    var book = state.sachCho.find(function (b) { return b.maSB === id; });
    setPick({
      cells: book.oPhuHop,
      text: 'Chọn ô cho "' + book.tenSach + '"',
      run: function (cell) { return send('/books/' + id + '/place', { viTri: cell }, 'Ô đã hoàn thành'); }
    });
  }

  function chooseCard(id) {
    var card = state.cacThe.find(function (c) { return c.maThe === id; });
    if (card.loai === 'TANG') { openGift(card); return; }
    var joker = card.loai === 'JOKER';
    var cells = openCells(joker);
    if (!cells.length) { OB.toast('Hiện chưa có ô nào dùng được thẻ này', 'warning'); return; }
    setPick({
      cells: cells,
      text: joker ? 'Chọn ô muốn hoàn thành bằng Joker' : 'Chọn ô muốn đổi nhiệm vụ',
      run: function (cell) {
        return send('/cards/' + id + (joker ? '/joker' : '/swap'), { viTri: cell },
          joker ? 'Joker đã hoàn thành ô này' : 'Đã đổi nhiệm vụ');
      }
    });
  }

  function openGift(card) {
    var options = state.cacThe.filter(function (c) { return c.loai !== 'TANG'; });
    if (!options.length) { OB.toast('Bạn cần có thẻ Đổi hoặc Joker để tặng', 'warning'); return; }
    giftCard = card.maThe;
    $('bingoGiftCard').innerHTML = options.map(function (c) {
      return '<option value="' + c.maThe + '">Thẻ ' + CARDS[c.loai].ten + '</option>';
    }).join('');
    $('bingoGiftEmail').value = '';
    show('bingoGiftError', false);
    modal('bingoGiftModal').show();
  }

  function sendGift(event) {
    event.preventDefault();
    $('bingoGiftSend').disabled = true;
    send('/cards/' + giftCard + '/gift', {
      maTheTang: Number($('bingoGiftCard').value), email: $('bingoGiftEmail').value.trim()
    }, 'Đã tặng thẻ').then(function (ok) {
      if (ok) { modal('bingoGiftModal').hide(); }
    }, function (err) {
      $('bingoGiftError').textContent = err.message;
      show('bingoGiftError', true);
    }).then(function () { $('bingoGiftSend').disabled = false; });
  }

  function openCell(position) {
    var cell = state.cacO[position];
    var level = LEVELS[cell.cap];
    $('bingoCellLevel').className = 'bingo-level ' + level[1];
    $('bingoCellLevel').textContent = 'Ô ' + level[0].toLowerCase();
    $('bingoCellTitle').textContent = cell.tieuDe;
    modal('bingoCellModal').show();
    var id = ++suggestId;
    if (cell.daXong) {
      $('bingoCellBody').innerHTML = '<p class="mb-0">' + (cell.dungJoker ? 'Hoàn thành bằng thẻ Joker.'
        : 'Hoàn thành nhờ cuốn <strong>' + esc(cell.tenSach || 'đã mua') + '</strong>.') + '</p>';
      return;
    }
    $('bingoCellBody').innerHTML = '<p class="text-muted mb-0">Đang tìm sách phù hợp...</p>';
    OB.request('GET', '/api/bingo/books?viTri=' + position).then(function (books) {
      if (id !== suggestId) { return; }
      $('bingoCellBody').innerHTML = books.length ? '<p class="text-muted mb-1">Những cuốn đang bán hợp với ô này</p><ul class="bingo-suggest">'
        + books.map(function (b) {
          return '<li><a href="/books/' + b.maSach + '"><span><strong>' + esc(b.tenSach) + '</strong><small>' + esc(b.tacGia || '')
            + '</small></span><span>' + OB.formatMoney(b.giaBan) + '</span></a></li>';
        }).join('') + '</ul>' : '<p class="mb-0">Bạn đang có sách hoặc đơn sắp giao khớp với ô này.</p>';
    }, function (err) {
      if (id === suggestId) { $('bingoCellBody').innerHTML = '<p class="text-danger mb-0">' + esc(err.message) + '</p>'; }
    });
  }

  function load() {
    if (busy) { return; }
    OB.request('GET', '/api/bingo').then(apply, function (err) {
      if (Auth.handleAuthError && Auth.handleAuthError(err)) { return; }
      message(err.message || 'Chưa mở được bảng chơi.', '<br><button type="button" class="btn btn-accent" id="bingoRetry">Thử lại</button>');
      $('bingoRetry').addEventListener('click', load);
    });
  }

  board.addEventListener('click', function (event) {
    var button = event.target.closest('[data-cell]');
    if (!button || button.disabled) { return; }
    var position = Number(button.getAttribute('data-cell'));
    if (!pick) { openCell(position); return; }
    if (pick.cells.indexOf(position) >= 0) { pick.run(position).catch(fail); }
  });
  $('bingoBooks').addEventListener('click', function (event) {
    var button = event.target.closest('[data-book]');
    if (button) { chooseBook(Number(button.getAttribute('data-book'))); }
  });
  $('bingoCards').addEventListener('click', function (event) {
    var button = event.target.closest('[data-card]');
    if (button) { chooseCard(Number(button.getAttribute('data-card'))); }
  });
  $('bingoRewards').addEventListener('click', function (event) {
    var open = event.target.closest('[data-open]');
    var copy = event.target.closest('[data-copy]');
    if (open) { send('/rewards/' + open.getAttribute('data-open') + '/open', undefined, 'Túi mù đã mở').catch(fail); }
    if (copy && navigator.clipboard) {
      navigator.clipboard.writeText(copy.getAttribute('data-copy')).then(function () { OB.toast('Đã sao chép mã', 'success'); }, function () {});
    }
  });
  $('bingoPickCancel').addEventListener('click', function () { setPick(null); });
  document.addEventListener('keydown', function (event) {
    if (event.key === 'Escape' && pick) { setPick(null); }
  });
  $('bingoGiftForm').addEventListener('submit', sendGift);

  if (!Auth.isLoggedIn()) {
    message('Đăng nhập để nhận bảng của riêng bạn.', '<br><a class="btn btn-accent" href="' + esc(Auth.loginUrl('/bingo')) + '">Đăng nhập</a>');
  } else if (!Auth.hasRole('KHACH_HANG')) {
    message('Bingo dành cho tài khoản khách hàng. Hãy chuyển sang vai trò Khách hàng để chơi.');
  } else {
    load();
    if (OB.notifications && OB.notifications.refreshOn) {
      OB.notifications.refreshOn(EVENTS, load, function () { return !busy && !pick; });
    }
  }
})();
