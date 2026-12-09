(function () {
    var userIdInput = document.getElementById('userId');
    var realNameInput = document.getElementById('realName');
    var nicknameForm = document.getElementById('nicknameForm');
    var passwordForm = document.getElementById('passwordForm');
    var oldPassword = document.getElementById('oldPassword');
    var newPassword = document.getElementById('newPassword');
    var confirmPassword = document.getElementById('confirmPassword');
    var pullForm = document.getElementById('pullForm');
    var allowPull = document.getElementById('allowPull');

    function fill(user) {
        userIdInput.value = user.userId;
        realNameInput.value = user.realName;
        allowPull.checked = user.allowPull;
    }

    nicknameForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        var name = realNameInput.value.trim();
        if (!name) {
            toast('昵称不能为空', true);
            return;
        }
        var result = await apiPost('api/profile', { action: 'nickname', realName: name });
        if (result.body.code === 'SUCCESS') {
            currentUser.realName = result.body.data.realName;
            document.getElementById('userName').textContent = currentUser.realName;
            toast('昵称已修改');
        } else {
            toast(result.body.message || '修改失败', true);
        }
    });

    passwordForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        if (!oldPassword.value || !newPassword.value) {
            toast('原密码和新密码都要填', true);
            return;
        }
        if (newPassword.value !== confirmPassword.value) {
            toast('两次输入的新密码不一样', true);
            return;
        }
        var result = await apiPost('api/profile', {
            action: 'password',
            oldPassword: oldPassword.value,
            newPassword: newPassword.value
        });
        if (result.body.code === 'SUCCESS') {
            toast('密码已修改');
            passwordForm.reset();
        } else {
            toast(result.body.message || '修改失败', true);
        }
    });

    pullForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        var result = await apiPost('api/profile', {
            action: 'pull',
            allowPull: allowPull.checked ? '1' : '0'
        });
        if (result.body.code === 'SUCCESS') {
            currentUser.allowPull = result.body.data.allowPull;
            toast(allowPull.checked ? '已允许被拉入活动' : '已关闭被拉入活动');
        } else {
            toast(result.body.message || '保存失败', true);
        }
    });

    initPage(null).then(function (user) {
        if (!user) {
            return;
        }
        if (user.role !== 'student' && user.role !== 'teacher') {
            location.replace(homeFor(user.role));
            return;
        }
        if (user.role === 'teacher') {
            document.getElementById('pullPanel').hidden = true;
        }
        fill(user);
    });
})();
