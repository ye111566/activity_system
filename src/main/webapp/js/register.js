(function () {
    var form = document.getElementById('registerForm');
    var username = document.getElementById('username');
    var password = document.getElementById('password');
    var role = document.getElementById('role');
    var message = document.getElementById('message');
    var button = document.getElementById('registerBtn');

    function show(text) {
        message.textContent = text;
    }

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        show('');
        if (!username.value.trim() || !password.value) {
            show('用户名和密码都要填');
            return;
        }

        button.disabled = true;
        button.textContent = '注册中...';
        var result = await apiPost('api/register', {
            username: username.value.trim(),
            password: password.value,
            role: role.value
        });
        button.disabled = false;
        button.textContent = '注册';

        if (result.body.code === 'SUCCESS') {
            alert('注册成功 请登录');
            location.replace('index.html');
            return;
        }
        show(result.body.message || '注册失败 请重试');
    });
})();
