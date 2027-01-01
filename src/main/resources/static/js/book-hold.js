(function () {
  'use strict';

  var OB = window.BookLoop;
  var box = document.getElementById('bookHold');
  if (!OB || !box) { return; }

  var Auth = OB.auth;
  var maSach = Number(box.getAttribute('data-ma-sach'));
  var soldOut = Number(box.getAttribute('data-ton')) <= 0;
  var URL_HOLD = '/api/membership/holds/' + maSach;

  function draw(html) {
    box.innerHTML = html;
    box.classList.toggle('d-none', !html);
  }

  function invite() {
    draw(soldOut ? '<p>Hội viên được giữ trước một cuốn khi sách có lại. <a href="/hoi-vien">Xem gói hội viên</a></p>' : '');
  }

  function render(hold) {
    if (hold.trangThai === 'DANG_GIU') {
      draw('<p><strong>BookLoop đang giữ 1 cuốn cho bạn</strong> đến ' + new Date(hold.giuDen).toLocaleString('vi-VN', { hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit' })
        + '.</p><button type="button" class="btn btn-accent" data-add-to-cart data-buy-now data-so-luong="1" data-ma-sach="' + maSach + '">Mua cuốn đang giữ</button>'
        + ' <button type="button" class="btn btn-link" data-hold="DELETE">Không mua nữa</button>');
    } else if (hold.trangThai === 'DANG_CHO') {
      draw('<p>Bạn đứng thứ <strong>' + hold.viTri + '</strong> trong hàng chờ. Có sách là BookLoop giữ cho bạn 24 giờ và báo ngay.</p>'
        + '<button type="button" class="btn btn-outline-brown" data-hold="DELETE">Bỏ chờ</button>');
    } else if (!soldOut) {
      draw('');
    } else if (hold.hoiVien) {
      draw('<p>Sách đang hết. Là hội viên, bạn được giữ trước một cuốn khi có lại.</p>'
        + '<button type="button" class="btn btn-accent" data-hold="POST">Giữ cho tôi khi có lại</button>');
    } else {
      invite();
    }
  }

  function load() {
    OB.request('GET', URL_HOLD).then(render, invite);
  }

  box.addEventListener('click', function (event) {
    var button = event.target.closest('[data-hold]');
    if (!button || button.disabled) { return; }
    button.disabled = true;
    OB.request(button.getAttribute('data-hold'), URL_HOLD).then(render, function (err) {
      button.disabled = false;
      OB.toast(err.message, 'danger', { duration: 5000 });
    });
  });

  if (!Auth.isLoggedIn()) { invite(); return; }
  if (!Auth.hasRole('KHACH_HANG')) { return; }
  load();
  if (OB.notifications && OB.notifications.refreshOn) { OB.notifications.refreshOn(['HOI_VIEN_CO_SACH'], load); }
})();
