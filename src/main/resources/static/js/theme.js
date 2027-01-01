/*
 * Đổi giao diện: Mặc định, Tối, Tạp chí.
 * File này nạp ở đầu trang để đặt data-theme trước khi vẽ, không thì trang chớp sáng rồi mới tối.
 * Màu của từng theme nằm cuối css/style.css.
 */
(function () {
  'use strict';

  // Đừng tạo window.BookLoop ở đây, auth.js thấy có rồi là bỏ qua
  if (window.BookLoopTheme) { return; }

  var STORAGE_KEY = 'bookloop_theme';
  var DEFAULT_THEME = 'default';
  var DARK_THEME = 'dark';
  var THEMES = [DEFAULT_THEME, DARK_THEME, 'magazine'];

  var root = document.documentElement;
  var current = DEFAULT_THEME;

  function valid(theme) {
    return THEMES.indexOf(theme) === -1 ? DEFAULT_THEME : theme;
  }

  function read() {
    try { return valid(window.localStorage.getItem(STORAGE_KEY)); } catch (e) { return DEFAULT_THEME; }
  }

  function save(theme) {
    try {
      if (theme === DEFAULT_THEME) {
        window.localStorage.removeItem(STORAGE_KEY);
      } else {
        window.localStorage.setItem(STORAGE_KEY, theme);
      }
    } catch (e) { }
  }

  // Đánh dấu cái đang chọn, một trang có thể có nhiều menu
  function markOptions() {
    var options = document.querySelectorAll('[data-theme-option]');
    for (var i = 0; i < options.length; i++) {
      var active = options[i].getAttribute('data-theme-option') === current;
      options[i].classList.toggle('is-current', active);
      options[i].setAttribute('aria-checked', active ? 'true' : 'false');
    }
  }

  function apply(theme) {
    current = valid(theme);

    if (current === DEFAULT_THEME) {
      root.removeAttribute('data-theme');
    } else {
      root.setAttribute('data-theme', current);
    }

    // Bootstrap có sẵn nền tối cho ô nhập, bảng, modal
    if (current === DARK_THEME) {
      root.setAttribute('data-bs-theme', 'dark');
    } else {
      root.removeAttribute('data-bs-theme');
    }

    markOptions();
  }

  function set(theme) {
    apply(theme);
    save(current);
  }

  apply(read());

  document.addEventListener('click', function (event) {
    var option = event.target.closest ? event.target.closest('[data-theme-option]') : null;
    if (!option) { return; }
    event.preventDefault();
    set(option.getAttribute('data-theme-option'));
  });

  // Lúc này menu chưa có, trang tải xong phải đánh dấu lại
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', markOptions);
  }

  // Đổi ở tab này thì tab khác đổi theo
  window.addEventListener('storage', function (event) {
    if (event.key === STORAGE_KEY) { apply(read()); }
  });

  window.BookLoopTheme = {
    themes: THEMES.slice(),
    get: function () { return current; },
    set: set
  };
})();
