(function () {
    var form = document.getElementById('loginForm');
    var username = document.getElementById('username');
    var password = document.getElementById('password');
    var message = document.getElementById('message');
    var button = document.getElementById('loginBtn');

    function show(text) {
        message.textContent = text;
    }

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        show('');
        if (!username.value.trim() || !password.value) {
            show('请输入用户名和密码');
            return;
        }

        button.disabled = true;
        button.textContent = '登录中...';
        var result = await apiPost('api/login', {
            username: username.value.trim(),
            password: password.value
        });
        button.disabled = false;
        button.textContent = '登录';

        if (result.body.code === 'SUCCESS') {
            if (result.body.data.role === 'admin') {
                location.replace('admin.html');
            } else {
                location.replace('activities.html');
            }
            return;
        }
        show(result.body.message || '登录失败 请重试');
    });
})();
