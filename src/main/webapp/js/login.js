(function () {
    var form = document.getElementById('loginForm');
    var userId = document.getElementById('userId');
    var password = document.getElementById('password');
    var message = document.getElementById('message');
    var button = document.getElementById('loginBtn');

    function show(text) {
        message.textContent = text;
    }

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        show('');
        if (!userId.value.trim() || !password.value) {
            show('请输入用户ID和密码');
            return;
        }

        button.disabled = true;
        button.textContent = '登录中...';
        var result = await apiPost('api/login', {
            userId: userId.value.trim(),
            password: password.value
        });
        button.disabled = false;
        button.textContent = '登录';

        if (result.body.code === 'SUCCESS') {
            location.replace(homeFor(result.body.data.role));
            return;
        }
        show(result.body.message || '登录失败 请重试');
    });
})();
